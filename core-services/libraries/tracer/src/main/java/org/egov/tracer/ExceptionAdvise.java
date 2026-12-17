package org.egov.tracer;

import com.fasterxml.jackson.core.JsonParseException;
import com.fasterxml.jackson.databind.JsonMappingException;
import com.jayway.jsonpath.DocumentContext;
import com.jayway.jsonpath.JsonPath;
import lombok.extern.slf4j.Slf4j;
import org.egov.tracer.config.TracerProperties;
import org.egov.tracer.http.filters.MultiReadRequestWrapper;
import org.egov.tracer.kafka.ErrorQueueProducer;
import org.egov.tracer.model.*;
import org.egov.tracer.model.Error;
import org.slf4j.MDC;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.util.ObjectUtils;
import org.springframework.validation.BindException;
import org.springframework.validation.BindingResult;
import org.springframework.validation.ObjectError;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.client.ResourceAccessException;

import jakarta.servlet.ServletInputStream;
import jakarta.servlet.http.HttpServletRequest;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.egov.tracer.constants.TracerConstants.*;


@ControllerAdvice
@Slf4j
@Order(Ordered.LOWEST_PRECEDENCE)
@EnableConfigurationProperties({TracerProperties.class})
public class ExceptionAdvise {

    private static final Pattern JSON_MAPPING_MESSAGE_PATTERN = Pattern.compile(
            "Can not deserialize instance of (?:[a-z]+\\.)+(?<objecttype>[^ ]+).*\\[\"(?<objectname>[^\"]+)\"\\].*",
            Pattern.CASE_INSENSITIVE | Pattern.DOTALL);

    @Value("${tracer.errors.provideExceptionInDetails:false}")
    private boolean provideExceptionInDetails;

    private final ErrorQueueProducer errorQueueProducer;
    private final TracerProperties tracerProperties;

    public ExceptionAdvise(ErrorQueueProducer errorQueueProducer, TracerProperties tracerProperties) {
        this.errorQueueProducer = errorQueueProducer;
        this.tracerProperties = tracerProperties;
    }

    @ExceptionHandler(value = Exception.class)
    @ResponseBody
    public ResponseEntity<Object> exceptionHandler(HttpServletRequest request, Exception ex) {
        String contentType = request.getContentType();
        boolean isJsonContentType = contentType != null && contentType.toLowerCase().contains("application/json");
        log.error("Exception caught in tracer ", ex);
        String body = readRequestBody(request);

        Optional<ResponseEntity<Object>> earlyResponse =
                handleServiceCallException(request, ex, body, isJsonContentType);
        if (earlyResponse.isPresent()) {
            return earlyResponse.get();
        }

        ErrorRes errorRes = new ErrorRes();
        List<Error> errors = new ArrayList<>();

        try {
            populateErrorsForException(ex, request, errors, errorRes);
            enrichDefaultOrDetailedErrors(request, ex, errorRes);
            sendErrorMessage(body, ex, request.getRequestURL().toString(), errorRes, isJsonContentType);
        } catch (Exception tracerException) {
            log.error("Error in tracer", tracerException);
            errorRes.setErrors(new ArrayList<>(Collections.singletonList(
                    new Error("TracerException", "An unhandled exception occurred in tracer handler", null, null))));
        }
        return new ResponseEntity<>(errorRes, HttpStatus.BAD_REQUEST);
    }

    private Optional<ResponseEntity<Object>> handleServiceCallException(HttpServletRequest request, Exception ex,
                                                                        String body, boolean isJsonContentType) {
        if (!(ex instanceof ServiceCallException serviceCallException)) {
            return Optional.empty();
        }
        ErrorRes errorRes = new ErrorRes();
        sendErrorMessage(body, ex, request.getRequestURL().toString(), errorRes, isJsonContentType);
        if (tracerProperties.isShouldPublishErrorDetailsFlag()) {
            prepareErrorDetailsAndInvokeExceptionHandler(request, ex);
        }
        DocumentContext documentContext = JsonPath.parse(serviceCallException.getError());
        LinkedHashMap<Object, Object> linkedHashMap = documentContext.json();
        return Optional.of(new ResponseEntity<>(linkedHashMap, HttpStatus.BAD_REQUEST));
    }

    private void populateErrorsForException(Exception ex, HttpServletRequest request, List<Error> errors,
                                            ErrorRes errorRes) {
        if (ex instanceof HttpMediaTypeNotSupportedException) {
            errorRes.setErrors(new ArrayList<>(Collections.singletonList(new Error("UnsupportedMediaType",
                    "An unsupported media Type was used - " + request.getContentType(), null, null))));
        } else if (ex instanceof ResourceAccessException) {
            errors.add(buildError("ResourceAccessError", "An error occurred while accessing a underlying resource", null));
            errorRes.setErrors(errors);
        } else if (ex instanceof HttpMessageNotReadableException) {
            errors.add(buildHttpMessageNotReadableError((HttpMessageNotReadableException) ex, request));
            errorRes.setErrors(errors);
        } else if (ex instanceof MethodArgumentNotValidException argumentNotValidException) {
            errorRes.setErrors(getBindingErrors(argumentNotValidException.getBindingResult(), errors));
        } else if (ex instanceof CustomBindingResultExceprion customBindingResultExceprion) {
            errorRes.setErrors(getBindingErrors(customBindingResultExceprion.getBindingResult(), errors));
        } else if (ex instanceof CustomException customException) {
            populateCustomErrors(customException, errors);
            errorRes.setErrors(errors);
        } else if (ex instanceof MissingServletRequestParameterException exception) {
            Error error = new Error();
            error.setCode("");
            error.setMessage(exception.getMessage());
            error.setParams(Collections.singletonList(exception.getParameterName()));
            errors.add(error);
            errorRes.setErrors(errors);
        } else if (ex instanceof BindException bindException) {
            errorRes.setErrors(getBindingErrors(bindException.getBindingResult(), errors));
        }
    }

    private Error buildHttpMessageNotReadableError(HttpMessageNotReadableException ex, HttpServletRequest request) {
        Error err = new Error();
        String message = ex.getMessage();

        if (ex.getCause() instanceof JsonMappingException) {
            Matcher match = JSON_MAPPING_MESSAGE_PATTERN.matcher(message);
            if (match.find()) {
                err.setMessage("Failed to parse field - " + match.group("objectname")
                        + ". Expected type is " + match.group("objecttype"));
            } else {
                err.setMessage("Failed to deserialize certain JSON fields");
            }
            err.setCode("JsonMappingException");
        } else if (ex.getCause() instanceof JsonParseException jsonParseException) {
            err.setCode("JsonParseException");
            String parseMessage = jsonParseException.getMessage();
            parseMessage = parseMessage.replaceAll("Source: [^;]+; ", "");
            parseMessage = parseMessage.replaceAll(" \\(code \\d+\\)", "");
            parseMessage = parseMessage.replace("\n", "");
            err.setMessage(parseMessage);
        } else {
            err.setMessage("JSON body has errors or is missing");
            logJsonBodyParseFailure(request);
            err.setCode("MissingJsonException");
        }
        return err;
    }

    private void logJsonBodyParseFailure(HttpServletRequest request) {
        try {
            JsonPath.parse(request).json();
        } catch (Exception jsonParseException) {
            log.error("Error while parsing JSON", jsonParseException);
        }
    }

    private static Error buildError(String code, String message, String description) {
        Error err = new Error();
        err.setCode(code);
        err.setMessage(message);
        err.setDescription(description);
        return err;
    }

    private void enrichDefaultOrDetailedErrors(HttpServletRequest request, Exception ex, ErrorRes errorRes) {
        if (errorRes.getErrors() == null || errorRes.getErrors().isEmpty()) {
            String exceptionName = ex.getClass().getSimpleName();
            String exceptionMessage = ex.getMessage();
            errorRes.setErrors(new ArrayList<>(Collections.singletonList(
                    new Error(exceptionName, "An unhandled exception occurred on the server", exceptionMessage, null))));
            if (tracerProperties.isShouldPublishErrorDetailsFlag()) {
                prepareErrorDetailsAndInvokeExceptionHandler(request, ex);
            }
        } else if (provideExceptionInDetails) {
            StringWriter sw = new StringWriter();
            try (PrintWriter pw = new PrintWriter(sw)) {
                ex.printStackTrace(pw);
            }
            errorRes.getErrors().get(0).setDescription(sw.toString());
        }
    }

    private static String readRequestBody(HttpServletRequest request) {
        try {
            if (request instanceof MultiReadRequestWrapper) {
                ServletInputStream stream = request.getInputStream();
                return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
            }
            return "Unable to retrieve request body";
        } catch (IOException ignored) {
            return "Unable to retrieve request body";
        }
    }

    /**
     * This method is an overloaded sister method of error handling interceptor method
     * to enable modules to invoke it based on the error details they have prepared
     * to allow them to store these errors and retry them.
     *
     * @param errorDetails error details to index
     */
    public void exceptionHandler(List<ErrorDetail> errorDetails) {
        errorDetails.forEach(errorDetail ->
                errorDetail.getErrors().forEach(errorEntity -> {
                    Exception ex = errorEntity.getException();
                    log.error(EXCEPTION_CAUGHT_IN_TRACER_MSG, ex);
                }));

        List<ErrorDetailDTO> errorDetailsForIndexing = new ArrayList<>();
        AuditDetails auditDetails = AuditDetails.builder()
                .createdTime(System.currentTimeMillis())
                .lastModifiedTime(System.currentTimeMillis())
                .build();

        errorDetails.forEach(errorDetail -> {
            ErrorDetailDTO errorDetailDTO = new ErrorDetailDTO();
            BeanUtils.copyProperties(errorDetail, errorDetailDTO);
            errorDetailDTO.setAuditDetails(auditDetails);
            errorDetailDTO.setStatus(Status.PENDING);

            if (ObjectUtils.isEmpty(errorDetailDTO.getApiDetails().getId())) {
                errorDetailDTO.setUuid(UUID.randomUUID().toString());
                errorDetailDTO.setRetryCount(0);
            } else {
                errorDetailDTO.setUuid(errorDetailDTO.getApiDetails().getId());
            }
            errorDetailsForIndexing.add(errorDetailDTO);
        });

        errorQueueProducer.sendErrorDetails(errorDetailsForIndexing);
    }

    private void prepareErrorDetailsAndInvokeExceptionHandler(HttpServletRequest request, Exception ex) {
        String contentType = request.getContentType();
        String body = readRequestBodyOrDefault(request);

        ApiDetails apiDetails = new ApiDetails();
        apiDetails.setRequestBody(body);
        apiDetails.setContentType(contentType);
        apiDetails.setUrl(request.getRequestURL().toString());

        ErrorEntity errorEntity = new ErrorEntity();
        errorEntity.setErrorType(ErrorType.RECOVERABLE);
        errorEntity.setErrorMessage(ex.getMessage());
        errorEntity.setErrorCode(UNHANDLED_EXCEPTION_ERROR_CODE);
        errorEntity.setException(ex);

        ErrorDetail errorDetail = new ErrorDetail();
        errorDetail.setApiDetails(apiDetails);
        errorDetail.setErrors(Collections.singletonList(errorEntity));

        exceptionHandler(Collections.singletonList(errorDetail));
    }

    private static String readRequestBodyOrDefault(HttpServletRequest request) {
        try {
            if (request instanceof MultiReadRequestWrapper) {
                ServletInputStream stream = request.getInputStream();
                return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
            }
            return UNABLE_TO_RETRIEVE_REQUEST_BODY_MSG;
        } catch (IOException ignored) {
            return UNABLE_TO_RETRIEVE_REQUEST_BODY_MSG;
        }
    }

    private List<Error> getBindingErrors(BindingResult bindingResult, List<Error> errors) {
        for (ObjectError objectError : bindingResult.getAllErrors()) {
            Error error = new Error();
            String[] codes = objectError.getCodes();
            error.setCode(codes[0]);
            error.setMessage(objectError.getDefaultMessage());
            errors.add(error);
        }
        return errors;
    }

    private void populateCustomErrors(CustomException customException, List<Error> errors) {
        Map<String, String> map = customException.getErrors();
        if (map != null && !map.isEmpty()) {
            for (Map.Entry<String, String> entry : map.entrySet()) {
                Error error = new Error();
                error.setCode(entry.getKey());
                error.setMessage(entry.getValue());
                errors.add(error);
            }
        } else {
            Error error = new Error();
            error.setCode(customException.getCode());
            error.setMessage(customException.getMessage());
            errors.add(error);
        }
    }

    void sendErrorMessage(String body, Exception ex, String source, boolean isJsonContentType) {
        publishErrorIfEnabled(body, ex, source, null, isJsonContentType);
    }

    void sendErrorMessage(String body, Exception ex, String source, ErrorRes errorRes, boolean isJsonContentType) {
        publishErrorIfEnabled(body, ex, source, errorRes, isJsonContentType);
    }

    private void publishErrorIfEnabled(String body, Exception ex, String source, ErrorRes errorRes,
                                       boolean isJsonContentType) {
        if (!tracerProperties.isErrorsPublish()) {
            return;
        }
        Object requestBody = resolveRequestBodyForPublishing(body, isJsonContentType);
        StackTraceElement[] elements = ex.getStackTrace();

        ErrorQueueContract.ErrorQueueContractBuilder builder = ErrorQueueContract.builder()
                .id(UUID.randomUUID().toString())
                .correlationId(MDC.get(CORRELATION_ID_MDC))
                .body(requestBody)
                .source(source)
                .ts(Instant.now().toEpochMilli())
                .exception(Arrays.asList(elements))
                .message(ex.getMessage());
        if (errorRes != null) {
            builder.errorRes(errorRes);
        }
        errorQueueProducer.sendMessage(builder.build());
    }

    private Object resolveRequestBodyForPublishing(String body, boolean isJsonContentType) {
        if (!isJsonContentType) {
            return body;
        }
        try {
            return JsonPath.parse(body).json();
        } catch (Exception exception) {
            return body;
        }
    }
}
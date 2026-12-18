package org.egov.tracer.model;

import lombok.Getter;

import java.util.Map;

@Getter
public class CustomException extends RuntimeException {

    private static final long serialVersionUID = 8859144435338793971L;

    private final String code;
    private final String message;
    private final Map<String, String> errors;

    public CustomException() {
        this(null, null, null);
    }

    public CustomException(String code, String message) {
        this(code, message, null);
    }

    public CustomException(Map<String, String> errors) {
        this(null, errors != null ? errors.toString() : null, errors);
    }

    private CustomException(String code, String message, Map<String, String> errors) {
        super(message);
        this.code = code;
        this.message = message;
        this.errors = errors;
    }
}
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
        this.code = null;
        this.message = null;
        this.errors = null;
    }

    public CustomException(String code, String message) {
        super(message);
        this.code = code;
        this.message = message;
        this.errors = null;
    }

    public CustomException(Map<String, String> errors) {
        super(errors == null ? null : errors.toString());
        this.message = errors == null ? null : errors.toString();
        this.errors = errors;
        this.code = null;
    }
}
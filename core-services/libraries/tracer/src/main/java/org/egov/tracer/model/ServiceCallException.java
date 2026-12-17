package org.egov.tracer.model;

import lombok.Getter;
import lombok.ToString;

@Getter
@ToString
public class ServiceCallException extends RuntimeException {
    private static final long serialVersionUID = 1L;
    private final String error;

    public ServiceCallException() {
        this.error = null;
    }

    public ServiceCallException(String error) {
        this.error = error;
    }
}
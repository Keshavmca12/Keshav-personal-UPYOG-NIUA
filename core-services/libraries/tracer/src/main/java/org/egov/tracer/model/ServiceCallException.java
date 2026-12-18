package org.egov.tracer.model;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.ToString;

@Getter
@ToString
@AllArgsConstructor
public class ServiceCallException extends RuntimeException {
    private static final long serialVersionUID = 1L;
    private final String error;

    public ServiceCallException() {
        this.error = null;
    }
}
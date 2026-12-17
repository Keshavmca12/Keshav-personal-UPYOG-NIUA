package org.egov.tracer.model;

import lombok.Getter;
import org.springframework.validation.BindingResult;

@Getter
public class CustomBindingResultExceprion extends RuntimeException {

    private static final long serialVersionUID = 4581677752337709974L;

    private final transient BindingResult bindingResult;

    public CustomBindingResultExceprion() {
        this.bindingResult = null;
    }

    public CustomBindingResultExceprion(BindingResult bindingResult) {
        this.bindingResult = bindingResult;
    }
}
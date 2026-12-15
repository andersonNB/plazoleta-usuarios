package com.pragma.usuarios.model.validation;

import com.pragma.usuarios.model.exception.BusinessException;

public final class DomainValidator {

    private DomainValidator() {
    }

    public static void requireNotNull(Object value, String message) {
        if (value == null) {
            throw new BusinessException(message);
        }
    }

    public static void requireText(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new BusinessException(message);
        }
    }

    public static void requireMatch(String value, String regex, String message) {
        if (value == null || !value.matches(regex)) {
            throw new BusinessException(message);
        }
    }

}

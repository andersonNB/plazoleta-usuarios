package com.pragma.usuarios.model.constants;

public final class ValidationPatterns {

    public static final String ONLY_NUMBERS = "^\\d+$";
    public static final String PHONE = "^\\+?\\d{1,12}$";
    public static final String EMAIL = "^(?=.{1,254}$)[^\\s@]+@[^\\s@.]+(\\.[^\\s@.]+)+$";

    private ValidationPatterns() {
    }

}

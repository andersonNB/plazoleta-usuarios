package com.pragma.usuarios.model.user;

import com.pragma.usuarios.model.constants.ErrorMessages;
import com.pragma.usuarios.model.constants.ValidationPatterns;
import com.pragma.usuarios.model.exception.BusinessException;
import com.pragma.usuarios.model.validation.DomainValidator;
import com.pragma.usuarios.model.role.Role;
import lombok.Builder;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.time.Period;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder(toBuilder = true)
public class User {

    private static final int MIN_AGE = 18;

    private Long id;
    private String nombre;
    private String apellido;
    private String documento;
    private String celular;
    private LocalDate fechaNacimiento;
    private String correo;
    private String clave;
    private Role rol;

    public void validate() {
        DomainValidator.requireText(nombre, ErrorMessages.NAME_REQUIRED);
        DomainValidator.requireText(apellido, ErrorMessages.LAST_NAME_REQUIRED);
        DomainValidator.requireText(documento, ErrorMessages.DOCUMENT_REQUIRED);
        DomainValidator.requireMatch(documento, ValidationPatterns.ONLY_NUMBERS, ErrorMessages.DOCUMENT_NUMERIC);
        DomainValidator.requireText(celular, ErrorMessages.PHONE_REQUIRED);
        DomainValidator.requireMatch(celular, ValidationPatterns.PHONE, ErrorMessages.PHONE_FORMAT);
        DomainValidator.requireText(correo, ErrorMessages.EMAIL_REQUIRED);
        DomainValidator.requireMatch(correo, ValidationPatterns.EMAIL, ErrorMessages.EMAIL_FORMAT);
        DomainValidator.requireText(clave, ErrorMessages.PASSWORD_REQUIRED);
    }

    public void validateAdult(LocalDate today) {
        DomainValidator.requireNotNull(fechaNacimiento, ErrorMessages.BIRTH_DATE_REQUIRED);

        if (Period.between(fechaNacimiento, today).getYears() < MIN_AGE) {
            throw new BusinessException(ErrorMessages.USER_UNDERAGE);
        }
    }

}

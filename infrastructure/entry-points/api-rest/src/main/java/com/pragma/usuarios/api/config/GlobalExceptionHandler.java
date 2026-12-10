package com.pragma.usuarios.api.config;

import com.pragma.usuarios.model.exception.BusinessException;
import com.pragma.usuarios.model.exception.InvalidCredentialsException;
import com.pragma.usuarios.model.exception.UserAlreadyExistsException;
import com.pragma.usuarios.model.exception.UserNotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

@RestControllerAdvice                                           // "atrapa errores de todos los controllers"
public class GlobalExceptionHandler {
    @ExceptionHandler(BusinessException.class)                  // cuando se lanza esta excepción...
    public ResponseEntity<Map<String, String>> handleBusiness(BusinessException ex) {
        return ResponseEntity.badRequest()                      // ...responde 400
                .body(Map.of("message", ex.getMessage()));      // con el mensaje del throw
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)    // falló @Valid del DTO
    public ResponseEntity<Map<String, String>> handleValidation(MethodArgumentNotValidException ex) {
        return ResponseEntity.badRequest().body(Map.of("message", "Datos invalidos"));
    }

    @ExceptionHandler(UserAlreadyExistsException.class)
    public ResponseEntity<Map<String, String>> handleEmailExists(UserAlreadyExistsException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("message", ex.getMessage()));
    }

    @ExceptionHandler(UserNotFoundException.class)
    public ResponseEntity<Map<String, String>> handleIdNotFound(UserNotFoundException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("message", ex.getMessage()));
    }


    @ExceptionHandler(InvalidCredentialsException.class)
    public ResponseEntity<Map<String, String>> handleInvalidCredentials(InvalidCredentialsException ex) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("message", ex.getMessage()));
    }
}

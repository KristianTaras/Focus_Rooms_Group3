package hr.algebra.exception;

import hr.algebra.controller.PasswordController;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

// Handles only PasswordController errors, so GlobalExceptionHandler stays untouched
@RestControllerAdvice(assignableTypes = PasswordController.class)
public class PasswordExceptionHandler {

    @ExceptionHandler(WrongPasswordException.class)
    public ResponseEntity<Map<String, String>> wrongPassword(WrongPasswordException ex) {
        return ResponseEntity.badRequest().body(Map.of("error", ex.getMessage()));
    }

    @ExceptionHandler(SamePasswordException.class)
    public ResponseEntity<Map<String, String>> samePassword(SamePasswordException ex) {
        return ResponseEntity.badRequest().body(Map.of("error", ex.getMessage()));
    }
}

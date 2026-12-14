package hr.algebra.exception;

import hr.algebra.controller.AccountController;
import hr.algebra.controller.AuthController;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

@RestControllerAdvice(assignableTypes = {AccountController.class, AuthController.class})
public class AccountExceptionHandler {

    @ExceptionHandler(AccountDeactivatedException.class)
    public ResponseEntity<Map<String, String>> deactivated(AccountDeactivatedException ex) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("error", ex.getMessage()));
    }

    @ExceptionHandler(AccountStateException.class)
    public ResponseEntity<Map<String, String>> state(AccountStateException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("error", ex.getMessage()));
    }

    @ExceptionHandler(WrongPasswordException.class)
    public ResponseEntity<Map<String, String>> wrongPassword(WrongPasswordException ex) {
        return ResponseEntity.badRequest().body(Map.of("error", "Password is incorrect"));
    }
}

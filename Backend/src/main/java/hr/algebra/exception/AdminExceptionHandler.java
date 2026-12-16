package hr.algebra.exception;

import hr.algebra.controller.AdminRoomController;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

@RestControllerAdvice(assignableTypes = AdminRoomController.class)
public class AdminExceptionHandler {

    @ExceptionHandler(NotAdminException.class)
    public ResponseEntity<Map<String, String>> notAdmin(NotAdminException ex) {
        return error(HttpStatus.FORBIDDEN, ex);
    }

    @ExceptionHandler(InvalidRoomStatusException.class)
    public ResponseEntity<Map<String, String>> invalidStatus(InvalidRoomStatusException ex) {
        return error(HttpStatus.BAD_REQUEST, ex);
    }

    private static ResponseEntity<Map<String, String>> error(HttpStatus status, RuntimeException ex) {
        return ResponseEntity.status(status).body(Map.of("error", ex.getMessage()));
    }
}

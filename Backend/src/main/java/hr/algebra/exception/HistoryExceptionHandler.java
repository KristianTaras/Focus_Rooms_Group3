package hr.algebra.exception;

import hr.algebra.controller.RoomHistoryController;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

@RestControllerAdvice(assignableTypes = RoomHistoryController.class)
public class HistoryExceptionHandler {

    @ExceptionHandler(RoomNotFoundException.class)
    public ResponseEntity<Map<String, String>> roomNotFound(RoomNotFoundException ex) {
        return error(HttpStatus.NOT_FOUND, ex);
    }

    @ExceptionHandler(NotRoomParticipantException.class)
    public ResponseEntity<Map<String, String>> forbidden(NotRoomParticipantException ex) {
        return error(HttpStatus.FORBIDDEN, ex);
    }

    @ExceptionHandler(InvalidHistoryFilterException.class)
    public ResponseEntity<Map<String, String>> badFilter(InvalidHistoryFilterException ex) {
        return error(HttpStatus.BAD_REQUEST, ex);
    }

    private static ResponseEntity<Map<String, String>> error(HttpStatus status, RuntimeException ex) {
        return ResponseEntity.status(status).body(Map.of("error", ex.getMessage()));
    }
}

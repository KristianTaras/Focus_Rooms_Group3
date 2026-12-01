package hr.algebra.exception;

import hr.algebra.controller.RatingController;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

// Handles only RatingController errors, so GlobalExceptionHandler stays untouched
@RestControllerAdvice(assignableTypes = RatingController.class)
public class RatingExceptionHandler {

    @ExceptionHandler(RoomNotFoundException.class)
    public ResponseEntity<Map<String, String>> roomNotFound(RoomNotFoundException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", ex.getMessage()));
    }

    @ExceptionHandler(InvalidRatingException.class)
    public ResponseEntity<Map<String, String>> invalidRating(InvalidRatingException ex) {
        return ResponseEntity.badRequest().body(Map.of("error", ex.getMessage()));
    }

    @ExceptionHandler(DuplicateRatingException.class)
    public ResponseEntity<Map<String, String>> duplicateRating(DuplicateRatingException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("error", ex.getMessage()));
    }
}

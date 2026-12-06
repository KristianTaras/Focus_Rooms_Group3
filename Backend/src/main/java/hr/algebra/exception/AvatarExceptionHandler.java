package hr.algebra.exception;

import hr.algebra.controller.AvatarController;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.support.MissingServletRequestPartException;

import java.util.Map;

@RestControllerAdvice(assignableTypes = AvatarController.class)
public class AvatarExceptionHandler {

    @ExceptionHandler(InvalidImageException.class)
    public ResponseEntity<Map<String, String>> invalidImage(InvalidImageException ex) {
        return ResponseEntity.badRequest().body(Map.of("error", ex.getMessage()));
    }

    @ExceptionHandler(ImageTooLargeException.class)
    public ResponseEntity<Map<String, String>> tooLarge(ImageTooLargeException ex) {
        return ResponseEntity.status(HttpStatus.CONTENT_TOO_LARGE).body(Map.of("error", ex.getMessage()));
    }

    @ExceptionHandler(AvatarNotFoundException.class)
    public ResponseEntity<Map<String, String>> notFound(AvatarNotFoundException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", ex.getMessage()));
    }

    @ExceptionHandler(MissingServletRequestPartException.class)
    public ResponseEntity<Map<String, String>> missingFile(MissingServletRequestPartException ex) {
        return ResponseEntity.badRequest().body(Map.of("error", "Image file is required"));
    }
}

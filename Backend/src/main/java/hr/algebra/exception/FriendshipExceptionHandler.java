package hr.algebra.exception;

import hr.algebra.controller.FriendController;
import hr.algebra.controller.FriendRequestController;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

@RestControllerAdvice(assignableTypes = {FriendRequestController.class, FriendController.class})
public class FriendshipExceptionHandler {

    @ExceptionHandler(FriendRequestException.class)
    public ResponseEntity<Map<String, String>> invalid(FriendRequestException ex) {
        return error(HttpStatus.BAD_REQUEST, ex);
    }

    @ExceptionHandler(FriendshipConflictException.class)
    public ResponseEntity<Map<String, String>> conflict(FriendshipConflictException ex) {
        return error(HttpStatus.CONFLICT, ex);
    }

    @ExceptionHandler(NotFriendsException.class)
    public ResponseEntity<Map<String, String>> notFriends(NotFriendsException ex) {
        return error(HttpStatus.NOT_FOUND, ex);
    }

    @ExceptionHandler(FriendRequestNotFoundException.class)
    public ResponseEntity<Map<String, String>> notFound(FriendRequestNotFoundException ex) {
        return error(HttpStatus.NOT_FOUND, ex);
    }

    @ExceptionHandler(NotRequestRecipientException.class)
    public ResponseEntity<Map<String, String>> forbidden(NotRequestRecipientException ex) {
        return error(HttpStatus.FORBIDDEN, ex);
    }

    private static ResponseEntity<Map<String, String>> error(HttpStatus status, RuntimeException ex) {
        return ResponseEntity.status(status).body(Map.of("error", ex.getMessage()));
    }
}

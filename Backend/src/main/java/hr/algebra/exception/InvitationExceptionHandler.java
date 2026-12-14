package hr.algebra.exception;

import hr.algebra.controller.RoomInvitationController;
import hr.algebra.controller.StudyGroupInvitationController;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

@RestControllerAdvice(assignableTypes = {RoomInvitationController.class, StudyGroupInvitationController.class})
public class InvitationExceptionHandler {

    @ExceptionHandler(InvitationNotFoundException.class)
    public ResponseEntity<Map<String, String>> notFound(InvitationNotFoundException ex) {
        return error(HttpStatus.NOT_FOUND, ex);
    }

    @ExceptionHandler(NotInvitationRecipientException.class)
    public ResponseEntity<Map<String, String>> forbidden(NotInvitationRecipientException ex) {
        return error(HttpStatus.FORBIDDEN, ex);
    }

    @ExceptionHandler(InvitationConflictException.class)
    public ResponseEntity<Map<String, String>> conflict(InvitationConflictException ex) {
        return error(HttpStatus.CONFLICT, ex);
    }

    @ExceptionHandler(StudyGroupInvitationException.class)
    public ResponseEntity<Map<String, String>> badRequest(StudyGroupInvitationException ex) {
        return error(HttpStatus.BAD_REQUEST, ex);
    }

    private static ResponseEntity<Map<String, String>> error(HttpStatus status, RuntimeException ex) {
        return ResponseEntity.status(status).body(Map.of("error", ex.getMessage()));
    }
}

package hr.algebra.exception;

import hr.algebra.controller.NoteExportController;
import hr.algebra.controller.SharedNoteController;
import hr.algebra.export.InvalidNoteFormatException;
import hr.algebra.export.NoteSharingException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

@RestControllerAdvice(assignableTypes = {NoteExportController.class, SharedNoteController.class})
public class NoteExportExceptionHandler {

    @ExceptionHandler(RoomNotFoundException.class)
    public ResponseEntity<Map<String, String>> roomNotFound(RoomNotFoundException ex) {
        return error(HttpStatus.NOT_FOUND, ex);
    }

    @ExceptionHandler(NotRoomParticipantException.class)
    public ResponseEntity<Map<String, String>> forbidden(NotRoomParticipantException ex) {
        return error(HttpStatus.FORBIDDEN, ex);
    }

    @ExceptionHandler(InvalidNoteFormatException.class)
    public ResponseEntity<Map<String, String>> badFormat(InvalidNoteFormatException ex) {
        return error(HttpStatus.BAD_REQUEST, ex);
    }

    @ExceptionHandler(NoteSharingException.class)
    public ResponseEntity<Map<String, String>> badSharing(NoteSharingException ex) {
        return error(HttpStatus.BAD_REQUEST, ex);
    }

    private static ResponseEntity<Map<String, String>> error(HttpStatus status, RuntimeException ex) {
        return ResponseEntity.status(status).body(Map.of("error", ex.getMessage()));
    }
}

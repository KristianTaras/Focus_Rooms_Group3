package hr.algebra.controller;

import hr.algebra.export.ExportedNote;
import hr.algebra.export.NoteExportFacade;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/users/{userId}/rooms/{roomId}/note")
public class NoteExportController {

    private final NoteExportFacade notes;

    public NoteExportController(NoteExportFacade notes) {
        this.notes = notes;
    }

    @GetMapping
    public ResponseEntity<byte[]> download(@PathVariable Long userId,
                                           @PathVariable Long roomId,
                                           @RequestParam(defaultValue = "txt") String format) {
        ExportedNote note = notes.export(userId, roomId, format);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_TYPE, note.contentType())
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + note.fileName() + "\"")
                .body(note.content());
    }
}

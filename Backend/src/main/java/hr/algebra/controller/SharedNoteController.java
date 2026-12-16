package hr.algebra.controller;

import hr.algebra.dto.ShareNoteRequest;
import hr.algebra.dto.SharedNoteResponse;
import hr.algebra.export.NoteSharingService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/users/{userId}")
public class SharedNoteController {

    private final NoteSharingService sharing;

    public SharedNoteController(NoteSharingService sharing) {
        this.sharing = sharing;
    }

    @PostMapping("/rooms/{roomId}/note/share")
    public Map<String, Integer> share(@PathVariable Long userId, @PathVariable Long roomId,
                                      @Valid @RequestBody ShareNoteRequest request) {
        return Map.of("shared", sharing.share(userId, roomId, request.recipientIds(), request.format()));
    }

    @GetMapping("/shared-notes")
    public List<SharedNoteResponse> sharedWithMe(@PathVariable Long userId) {
        return sharing.sharedWith(userId);
    }
}

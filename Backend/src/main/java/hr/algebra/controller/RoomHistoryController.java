package hr.algebra.controller;

import hr.algebra.dto.RoomHistoryPage;
import hr.algebra.dto.RoomRecordResponse;
import hr.algebra.history.RoomHistoryService;
import hr.algebra.history.RoomRecordReader;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

// {userId} is the current user (until token authentication exists) – G3FR-376
// GET /api/users/{userId}/rooms?from=2026-12-01&to=2026-12-31&subjectId=3&page=0&size=10
// GET /api/users/{userId}/rooms/{roomId}/record
@RestController
@RequestMapping("/api/users/{userId}/rooms")
public class RoomHistoryController {

    private final RoomHistoryService history;
    private final RoomRecordReader records;

    public RoomHistoryController(RoomHistoryService history, RoomRecordReader records) {
        this.history = history;
        this.records = records;
    }

    @GetMapping
    public RoomHistoryPage history(@PathVariable Long userId,
                                   @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                   @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
                                   @RequestParam(required = false) Long subjectId,
                                   @RequestParam(required = false) Integer page,
                                   @RequestParam(required = false) Integer size) {
        return history.history(userId, from, to, subjectId, page, size);
    }

    @GetMapping("/{roomId}/record")
    public RoomRecordResponse record(@PathVariable Long userId, @PathVariable Long roomId) {
        return records.read(userId, roomId);
    }
}

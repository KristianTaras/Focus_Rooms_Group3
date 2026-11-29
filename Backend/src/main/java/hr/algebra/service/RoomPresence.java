package hr.algebra.service;

import hr.algebra.dto.ParticipantResponse;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

// In-memory list of who is connected to which room right now (per WebSocket session)
@Component
public class RoomPresence {

    private record Entry(Long roomId, ParticipantResponse participant) {}

    private final Map<String, Entry> sessions = new ConcurrentHashMap<>();

    public void add(String sessionId, Long roomId, ParticipantResponse participant) {
        sessions.put(sessionId, new Entry(roomId, participant));
    }

    // Returns the room the session was in, if any
    public Optional<Long> remove(String sessionId) {
        return Optional.ofNullable(sessions.remove(sessionId)).map(Entry::roomId);
    }

    public void clearRoom(Long roomId) {
        sessions.values().removeIf(e -> e.roomId().equals(roomId));
    }

    // One entry per user, even if the user is connected from several tabs
    public List<ParticipantResponse> online(Long roomId) {
        return sessions.values().stream()
                .filter(e -> e.roomId().equals(roomId))
                .map(Entry::participant)
                .distinct()
                .sorted(Comparator.comparing(ParticipantResponse::userId))
                .toList();
    }
}

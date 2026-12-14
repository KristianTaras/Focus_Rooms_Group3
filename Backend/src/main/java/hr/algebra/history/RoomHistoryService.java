package hr.algebra.history;

import hr.algebra.dto.RoomHistoryItem;
import hr.algebra.dto.RoomHistoryPage;
import hr.algebra.exception.InvalidHistoryFilterException;
import hr.algebra.exception.UserNotFoundException;
import hr.algebra.model.Room;
import hr.algebra.model.RoomParticipant;
import hr.algebra.model.RoomStatus;
import hr.algebra.repository.MessageRepository;
import hr.algebra.repository.RoomHistoryRepository;
import hr.algebra.repository.RoomParticipantRepository;
import hr.algebra.repository.UserRepository;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

// History of held rooms (G3FR-376): closed rooms the user took part in, newest first,
// with pagination and optional filters by date (from/to, inclusive) and topic.
@Service
@Transactional(readOnly = true)
public class RoomHistoryService {

    // Dates from the filter are days in Croatia, the app's time zone
    static final ZoneId ZONE = ZoneId.of("Europe/Zagreb");
    public static final int DEFAULT_SIZE = 10;
    public static final int MAX_SIZE = 50;

    private final RoomHistoryRepository rooms;
    private final RoomParticipantRepository participants;
    private final MessageRepository messages;
    private final UserRepository users;

    public RoomHistoryService(RoomHistoryRepository rooms, RoomParticipantRepository participants,
                              MessageRepository messages, UserRepository users) {
        this.rooms = rooms;
        this.participants = participants;
        this.messages = messages;
        this.users = users;
    }

    public RoomHistoryPage history(Long userId, LocalDate from, LocalDate to, Long subjectId,
                                   Integer page, Integer size) {
        if (!users.existsById(userId)) {
            throw new UserNotFoundException();
        }
        if (from != null && to != null && from.isAfter(to)) {
            throw new InvalidHistoryFilterException("Date 'from' must not be after 'to'");
        }

        Specification<Room> spec = participatedBy(userId).and(closed());
        if (from != null) {
            Instant start = from.atStartOfDay(ZONE).toInstant();
            spec = spec.and((room, query, cb) -> cb.greaterThanOrEqualTo(room.get("startTime"), start));
        }
        if (to != null) {
            Instant end = to.plusDays(1).atStartOfDay(ZONE).toInstant();
            spec = spec.and((room, query, cb) -> cb.lessThan(room.get("startTime"), end));
        }
        if (subjectId != null) {
            spec = spec.and((room, query, cb) -> cb.equal(room.get("subject").get("id"), subjectId));
        }

        int pageNumber = page == null ? 0 : Math.max(0, page);
        int pageSize = size == null ? DEFAULT_SIZE : Math.min(MAX_SIZE, Math.max(1, size));
        Page<Room> result = rooms.findAll(spec,
                PageRequest.of(pageNumber, pageSize, Sort.by(Sort.Order.desc("startTime"), Sort.Order.desc("id"))));

        return new RoomHistoryPage(result.getContent().stream().map(this::toItem).toList(),
                result.getNumber(), result.getSize(), result.getTotalElements(), result.getTotalPages());
    }

    // Rooms in which the user has a room_participants row
    private static Specification<Room> participatedBy(Long userId) {
        return (room, query, cb) -> {
            Subquery<Long> sub = query.subquery(Long.class);
            Root<RoomParticipant> participant = sub.from(RoomParticipant.class);
            sub.select(participant.<Long>get("id")).where(
                    cb.equal(participant.get("room").get("id"), room.get("id")),
                    cb.equal(participant.get("user").get("id"), userId));
            return cb.exists(sub);
        };
    }

    private static Specification<Room> closed() {
        return (room, query, cb) -> cb.equal(room.get("status"), RoomStatus.CLOSED);
    }

    private RoomHistoryItem toItem(Room room) {
        return new RoomHistoryItem(room.getId(), room.getStartTime(), room.getDurationMinutes(),
                room.getSubject() == null ? null : room.getSubject().getId(),
                room.getSubject() == null ? null : room.getSubject().getName(),
                room.isPrivate(), room.getHost().getUsername(),
                participants.findByRoomId(room.getId()).size(),
                messages.countByRoomId(room.getId()));
    }
}

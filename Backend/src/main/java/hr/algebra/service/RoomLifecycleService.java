package hr.algebra.service;

import hr.algebra.event.RoomClosedEvent;
import hr.algebra.model.Room;
import hr.algebra.model.RoomStatus;
import hr.algebra.repository.RoomSchedulingRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

// Starts and closes rooms based on server time (the server is the source of time)
@Service
public class RoomLifecycleService {

    public record Result(int started, int closed) {}

    private final RoomSchedulingRepository rooms;
    private final Clock clock;
    private final ApplicationEventPublisher events;

    public RoomLifecycleService(RoomSchedulingRepository rooms, Clock clock, ApplicationEventPublisher events) {
        this.rooms = rooms;
        this.clock = clock;
        this.events = events;
    }

    @Transactional
    public Result processDueRooms() {
        return processDueRooms(clock.instant());
    }

    @Transactional
    public Result processDueRooms(Instant now) {
        int started = 0;
        int closed = 0;

        // SCHEDULED -> ACTIVE when the start time is reached
        for (Room room : rooms.findByStatusAndStartTimeLessThanEqual(RoomStatus.SCHEDULED, now)) {
            room.start();
            started++;
        }

        // ACTIVE -> CLOSED when the duration has passed (also catches rooms started above,
        // e.g. after the server was down for the whole room duration)
        for (Room room : rooms.findByStatus(RoomStatus.ACTIVE)) {
            if (!endTime(room).isAfter(now)) {
                room.close();
                events.publishEvent(new RoomClosedEvent(room.getId(), now));
                closed++;
            }
        }
        return new Result(started, closed);
    }

    public static Instant endTime(Room room) {
        return room.getStartTime().plus(room.getDurationMinutes(), ChronoUnit.MINUTES);
    }
}

package hr.algebra.service;

import hr.algebra.event.RoomClosedEvent;
import hr.algebra.model.Room;
import hr.algebra.model.RoomStatus;
import hr.algebra.repository.RoomSchedulingRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RoomLifecycleServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-01T10:00:00Z");

    @Mock private RoomSchedulingRepository rooms;
    @Mock private ApplicationEventPublisher events;

    private RoomLifecycleService service() {
        return new RoomLifecycleService(rooms, Clock.fixed(NOW, ZoneOffset.UTC), events);
    }

    private Room room(Instant start, int minutes) {
        Room room = new Room();
        room.setStartTime(start);
        room.setDurationMinutes(minutes);
        return room;
    }

    private Room active(Instant start, int minutes) {
        Room room = room(start, minutes);
        room.start();
        return room;
    }

    // Repository mock that returns whatever is ACTIVE at the moment of the call
    private void givenRooms(List<Room> dueScheduled, List<Room> all) {
        when(rooms.findByStatusAndStartTimeLessThanEqual(eq(RoomStatus.SCHEDULED), any()))
                .thenReturn(dueScheduled);
        when(rooms.findByStatus(RoomStatus.ACTIVE)).thenAnswer(inv -> {
            List<Room> result = new ArrayList<>();
            for (Room r : all) if (r.getStatus() == RoomStatus.ACTIVE) result.add(r);
            return result;
        });
    }

    @Test
    void scheduledRoom_whoseStartTimeHasCome_isStarted() {
        Room room = room(NOW, 30);
        givenRooms(List.of(room), List.of(room));

        RoomLifecycleService.Result result = service().processDueRooms();

        assertThat(room.getStatus()).isEqualTo(RoomStatus.ACTIVE);
        assertThat(result).isEqualTo(new RoomLifecycleService.Result(1, 0));
    }

    @Test
    void activeRoom_isClosedExactlyWhenDurationEnds() {
        Room room = active(NOW.minusSeconds(30 * 60), 30);
        givenRooms(List.of(), List.of(room));

        RoomLifecycleService.Result result = service().processDueRooms();

        assertThat(room.getStatus()).isEqualTo(RoomStatus.CLOSED);
        assertThat(result).isEqualTo(new RoomLifecycleService.Result(0, 1));
    }

    @Test
    void activeRoom_beforeEnd_staysActive() {
        Room room = active(NOW.minusSeconds(29 * 60), 30);
        givenRooms(List.of(), List.of(room));

        service().processDueRooms();

        assertThat(room.getStatus()).isEqualTo(RoomStatus.ACTIVE);
    }

    @Test
    void missedRoom_isStartedAndClosedInTheSameRun() {
        Room room = room(NOW.minusSeconds(2 * 60 * 60), 60);
        givenRooms(List.of(room), List.of(room));

        RoomLifecycleService.Result result = service().processDueRooms();

        assertThat(room.getStatus()).isEqualTo(RoomStatus.CLOSED);
        assertThat(result).isEqualTo(new RoomLifecycleService.Result(1, 1));
    }

    @Test
    void nothingDue_changesNothing() {
        givenRooms(List.of(), List.of());

        assertThat(service().processDueRooms()).isEqualTo(new RoomLifecycleService.Result(0, 0));
    }

    @Test
    void closingRoom_publishesRoomClosedEvent() {
        Room room = active(NOW.minusSeconds(60 * 60), 30);
        givenRooms(List.of(), List.of(room));

        service().processDueRooms();

        verify(events).publishEvent(new RoomClosedEvent(room.getId(), NOW));
    }

    @Test
    void startingRoom_doesNotPublishClosedEvent() {
        Room room = room(NOW, 30);
        givenRooms(List.of(room), List.of(room));

        service().processDueRooms();

        verify(events, never()).publishEvent(any(RoomClosedEvent.class));
    }
}

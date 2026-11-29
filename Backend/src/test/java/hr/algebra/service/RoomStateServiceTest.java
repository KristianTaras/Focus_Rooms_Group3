package hr.algebra.service;

import hr.algebra.dto.RoomStateMessage;
import hr.algebra.exception.RoomJoinException;
import hr.algebra.model.Room;
import hr.algebra.repository.RoomRepository;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class RoomStateServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-01T10:05:00Z");

    private final RoomRepository rooms = mock(RoomRepository.class);
    private final RoomStateService service = new RoomStateService(rooms, Clock.fixed(NOW, ZoneOffset.UTC));

    @Test
    void state_containsStatusEndTimeAndServerTime() {
        Room room = new Room();
        room.setStartTime(Instant.parse("2026-12-01T10:00:00Z"));
        room.setDurationMinutes(30);
        room.start();
        when(rooms.findById(5L)).thenReturn(Optional.of(room));

        RoomStateMessage state = service.state(5L);

        assertThat(state.type()).isEqualTo("ROOM_STATE");
        assertThat(state.status()).isEqualTo("ACTIVE");
        assertThat(state.endsAt()).isEqualTo(Instant.parse("2026-12-01T10:30:00Z"));
        assertThat(state.serverTime()).isEqualTo(NOW);
    }

    @Test
    void state_ofUnknownRoom_throws() {
        when(rooms.findById(9L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.state(9L)).isInstanceOf(RoomJoinException.class);
    }
}

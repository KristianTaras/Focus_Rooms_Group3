package hr.algebra.history;

import hr.algebra.exception.NotRoomParticipantException;
import hr.algebra.exception.RoomNotFoundException;
import hr.algebra.repository.RoomParticipantRepository;
import hr.algebra.repository.RoomRepository;
import hr.algebra.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

// Unit tests (G3FR-376) for the Proxy: the real reader is called only after the access check passes
class AuthorizedRoomRecordReaderTest {

    private final RoomRecordService target = mock(RoomRecordService.class);
    private final RoomRepository rooms = mock(RoomRepository.class);
    private final RoomParticipantRepository participants = mock(RoomParticipantRepository.class);
    private final UserRepository users = mock(UserRepository.class);
    private final AuthorizedRoomRecordReader proxy =
            new AuthorizedRoomRecordReader(target, rooms, participants, users);

    @BeforeEach
    void setUp() {
        when(users.existsById(1L)).thenReturn(true);
        when(rooms.existsById(10L)).thenReturn(true);
    }

    @Test
    void participantGoesThroughToTheRealReader() {
        when(participants.existsByRoomIdAndUserId(10L, 1L)).thenReturn(true);

        proxy.read(1L, 10L);

        verify(target).read(1L, 10L);
    }

    @Test
    void nonParticipantIsStoppedBeforeTheRealReader() {
        when(participants.existsByRoomIdAndUserId(10L, 1L)).thenReturn(false);

        assertThatThrownBy(() -> proxy.read(1L, 10L)).isInstanceOf(NotRoomParticipantException.class);
        verify(target, never()).read(anyLong(), anyLong());
    }

    @Test
    void unknownRoomIsStoppedBeforeTheRealReader() {
        assertThatThrownBy(() -> proxy.read(1L, 99L)).isInstanceOf(RoomNotFoundException.class);
        verify(target, never()).read(anyLong(), anyLong());
    }
}

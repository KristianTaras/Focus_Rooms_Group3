package hr.algebra.invitation;

import hr.algebra.exception.InvalidRoomException;
import hr.algebra.model.Room;
import hr.algebra.model.User;
import hr.algebra.repository.RoomInvitationRepository;
import hr.algebra.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;

import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

// Unit tests (G3FR-371) without a database: rules and the service get fake dependencies
class InviteeRulesTest {

    private static User user(long id) {
        User u = new User();
        u.setId(id);
        u.setUsername("user" + id);
        return u;
    }

    private static Room roomOf(User host) {
        Room room = new Room();
        room.setHost(host);
        return room;
    }

    @Test
    void friendsOnlyRuleAcceptsFriendsAndRejectsOthers() {
        FriendsOnlyInviteeRule rule = new FriendsOnlyInviteeRule((a, b) -> a == 1L && b == 2L);
        Room room = roomOf(user(1));

        assertThatCode(() -> rule.check(room, user(2))).doesNotThrowAnyException();
        assertThatThrownBy(() -> rule.check(room, user(3)))
                .isInstanceOf(InvalidRoomException.class).hasMessage("You can only invite your friends");
    }

    @Test
    void everyRuleIsCheckedAndNothingIsSavedWhenOneFails() {
        RoomInvitationRepository invitations = mock(RoomInvitationRepository.class);
        UserRepository users = mock(UserRepository.class);
        when(users.findById(2L)).thenReturn(Optional.of(user(2)));
        when(users.findById(3L)).thenReturn(Optional.of(user(3)));
        List<Long> checked = new ArrayList<>();
        InviteeRule recording = (room, invitee) -> checked.add(invitee.getId());
        InviteeRule noThree = (room, invitee) -> {
            if (invitee.getId() == 3L) throw new InvalidRoomException("no");
        };
        RoomInvitationService service = new RoomInvitationService(invitations, users,
                List.of(recording, noThree), mock(ApplicationEventPublisher.class), Clock.systemUTC());

        assertThatThrownBy(() -> service.invite(roomOf(user(1)), List.of(2L, 3L)))
                .isInstanceOf(InvalidRoomException.class);
        assertThat(checked).containsExactly(2L, 3L);
        verify(invitations, never()).save(any());
    }

    @Test
    void emptyListSendsNothing() {
        RoomInvitationRepository invitations = mock(RoomInvitationRepository.class);
        RoomInvitationService service = new RoomInvitationService(invitations, mock(UserRepository.class),
                List.of(), mock(ApplicationEventPublisher.class), Clock.systemUTC());

        assertThat(service.invite(roomOf(user(1)), List.of())).isEmpty();
        assertThat(service.invite(roomOf(user(1)), null)).isEmpty();
        verify(invitations, never()).save(any());
    }
}

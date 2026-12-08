package hr.algebra.invitation;

import hr.algebra.dto.RoomInvitationResponse;
import hr.algebra.exception.InvalidRoomException;
import hr.algebra.exception.InvitationConflictException;
import hr.algebra.exception.InvitationNotFoundException;
import hr.algebra.exception.NotInvitationRecipientException;
import hr.algebra.model.Room;
import hr.algebra.model.RoomInvitation;
import hr.algebra.model.RoomStatus;
import hr.algebra.model.User;
import hr.algebra.repository.RoomInvitationRepository;
import hr.algebra.repository.UserRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;

// Changes invitations: sending (when a room is created), accepting and rejecting (G3FR-371).
// Reading the list is in InvitationQueryService.
@Service
public class RoomInvitationService implements InvitationSender {

    private final RoomInvitationRepository invitations;
    private final UserRepository users;
    private final List<InviteeRule> rules;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    public RoomInvitationService(RoomInvitationRepository invitations, UserRepository users,
                                 List<InviteeRule> rules, ApplicationEventPublisher events, Clock clock) {
        this.invitations = invitations;
        this.users = users;
        this.rules = rules;
        this.events = events;
        this.clock = clock;
    }

    // Duplicates and the host themselves are ignored; every invitee must pass all rules,
    // otherwise nothing is saved (the room is created in the same transaction)
    @Override
    @Transactional
    public List<RoomInvitationResponse> invite(Room room, Collection<Long> inviteeIds) {
        if (inviteeIds == null || inviteeIds.isEmpty()) {
            return List.of();
        }
        Set<Long> unique = new LinkedHashSet<>(inviteeIds);
        unique.remove(null);
        unique.remove(room.getHost().getId());

        List<User> invitees = new ArrayList<>();
        for (Long id : unique) {
            User invitee = users.findById(id).orElseThrow(() -> new InvalidRoomException("Invited user not found"));
            invitees.add(invitee);
        }
        invitees.forEach(invitee -> rules.forEach(rule -> rule.check(room, invitee)));

        return invitees.stream().map(invitee -> {
            RoomInvitationResponse response =
                    RoomInvitationResponse.from(invitations.save(new RoomInvitation(room, invitee, clock.instant())));
            events.publishEvent(new RoomInvitationEvent(invitee.getId(), response));
            return response;
        }).toList();
    }

    @Transactional
    public RoomInvitationResponse accept(Long userId, Long invitationId) {
        return respond(userId, invitationId, invitation -> invitation.accept(clock.instant()));
    }

    @Transactional
    public RoomInvitationResponse reject(Long userId, Long invitationId) {
        return respond(userId, invitationId, invitation -> invitation.reject(clock.instant()));
    }

    private RoomInvitationResponse respond(Long userId, Long invitationId, Consumer<RoomInvitation> action) {
        RoomInvitation invitation = invitations.findById(invitationId).orElseThrow(InvitationNotFoundException::new);
        if (!Objects.equals(invitation.getRecipient().getId(), userId)) {
            throw new NotInvitationRecipientException();
        }
        if (invitation.getRoom().getStatus() == RoomStatus.CLOSED) {
            throw new InvitationConflictException("Room is already closed");
        }
        try {
            action.accept(invitation);
        } catch (IllegalStateException e) {
            throw new InvitationConflictException(e.getMessage());
        }
        return RoomInvitationResponse.from(invitation);
    }
}

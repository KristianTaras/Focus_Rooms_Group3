package hr.algebra.invitation;

import hr.algebra.dto.RoomInvitationResponse;
import hr.algebra.exception.UserNotFoundException;
import hr.algebra.model.InvitationStatus;
import hr.algebra.model.RoomStatus;
import hr.algebra.repository.RoomInvitationRepository;
import hr.algebra.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.EnumSet;
import java.util.List;

// Received invitations: pending ones (to answer) and accepted ones (to open the room), for rooms that are not closed
@Service
@Transactional(readOnly = true)
public class InvitationQueryService {

    private final RoomInvitationRepository invitations;
    private final UserRepository users;

    public InvitationQueryService(RoomInvitationRepository invitations, UserRepository users) {
        this.invitations = invitations;
        this.users = users;
    }

    public List<RoomInvitationResponse> received(Long userId) {
        if (!users.existsById(userId)) {
            throw new UserNotFoundException();
        }
        return invitations.findForRecipient(userId,
                        EnumSet.of(InvitationStatus.PENDING, InvitationStatus.ACCEPTED), RoomStatus.CLOSED)
                .stream().map(RoomInvitationResponse::from).toList();
    }
}

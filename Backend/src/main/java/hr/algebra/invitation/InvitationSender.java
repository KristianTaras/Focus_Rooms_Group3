package hr.algebra.invitation;

import hr.algebra.dto.RoomInvitationResponse;
import hr.algebra.model.Room;

import java.util.Collection;
import java.util.List;

// D (Dependency Inversion) + I (Interface Segregation): RoomService only needs "invite these
// users to this room". It depends on this one-method interface, not on RoomInvitationService.
public interface InvitationSender {

    List<RoomInvitationResponse> invite(Room room, Collection<Long> inviteeIds);
}

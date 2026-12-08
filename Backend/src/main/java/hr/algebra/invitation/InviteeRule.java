package hr.algebra.invitation;

import hr.algebra.model.Room;
import hr.algebra.model.User;

// One condition a user must meet to be invited (G3FR-371).
// O (Open/Closed): a new condition (e.g. "the invitee's profile is public") is a new @Component;
//   RoomInvitationService does not change.
// L (Liskov Substitution): every rule only checks and, if the condition is not met, throws
//   InvalidRoomException with its own message; it never saves or changes anything.
public interface InviteeRule {

    void check(Room room, User invitee);
}

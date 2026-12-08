package hr.algebra.service;

import hr.algebra.dto.ParticipantResponse;
import hr.algebra.exception.RoomJoinException;
import hr.algebra.exception.UserNotFoundException;
import hr.algebra.model.Friendship;
import hr.algebra.model.FriendshipStatus;
import hr.algebra.model.Room;
import hr.algebra.model.RoomParticipant;
import hr.algebra.model.RoomStatus;
import hr.algebra.model.User;
import hr.algebra.repository.FriendshipRepository;
import hr.algebra.repository.RoomParticipantRepository;
import hr.algebra.repository.RoomRepository;
import hr.algebra.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RoomJoinService {

    private final RoomRepository rooms;
    private final UserRepository users;
    private final RoomParticipantRepository participants;
    private final FriendshipRepository friendships;

    public RoomJoinService(RoomRepository rooms, UserRepository users, RoomParticipantRepository participants,
                           FriendshipRepository friendships) {
        this.rooms = rooms;
        this.users = users;
        this.participants = participants;
        this.friendships = friendships;
    }

    // A user can join only an active room; joining again (e.g. after reconnect) is allowed
    @Transactional
    public ParticipantResponse join(Long roomId, Long userId) {
        Room room = rooms.findById(roomId).orElseThrow(() -> new RoomJoinException("Room not found"));
        if (room.getStatus() != RoomStatus.ACTIVE) {
            throw new RoomJoinException("Room is not active");
        }
        User user = users.findById(userId).orElseThrow(UserNotFoundException::new);
        checkPrivateRoomAccess(room, userId);

        if (!participants.existsByRoomIdAndUserId(roomId, userId)) {
            participants.save(new RoomParticipant(room, user));
        }
        return new ParticipantResponse(user.getId(), user.getUsername());
    }

    // A private room is open to the host and the host's friends (invitations: G3FR-371)
    private void checkPrivateRoomAccess(Room room, Long userId) {
        if (!room.isPrivate() || room.getHost().getId().equals(userId)) {
            return;
        }
        boolean friendOfHost = friendships.findBetween(room.getHost().getId(), userId).stream()
                .map(Friendship::getStatus)
                .anyMatch(status -> status == FriendshipStatus.ACCEPTED);
        if (!friendOfHost) {
            throw new RoomJoinException("Room is private");
        }
    }
}

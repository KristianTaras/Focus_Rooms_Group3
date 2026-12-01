package hr.algebra.service;

import hr.algebra.dto.CreateRatingRequest;
import hr.algebra.dto.RatingResponse;
import hr.algebra.exception.DuplicateRatingException;
import hr.algebra.exception.InvalidRatingException;
import hr.algebra.exception.RoomNotFoundException;
import hr.algebra.exception.UserNotFoundException;
import hr.algebra.model.Rating;
import hr.algebra.model.Room;
import hr.algebra.model.RoomStatus;
import hr.algebra.model.User;
import hr.algebra.repository.RatingRepository;
import hr.algebra.repository.RoomParticipantRepository;
import hr.algebra.repository.RoomRepository;
import hr.algebra.repository.UserRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

@Service
public class RatingService {

    private final RatingRepository ratings;
    private final RoomRepository rooms;
    private final UserRepository users;
    private final RoomParticipantRepository participants;

    public RatingService(RatingRepository ratings, RoomRepository rooms, UserRepository users,
                         RoomParticipantRepository participants) {
        this.ratings = ratings;
        this.rooms = rooms;
        this.users = users;
        this.participants = participants;
    }

    // Only someone who was in the room can rate it, once, after the room is closed
    public RatingResponse rate(Long roomId, CreateRatingRequest r) {
        Room room = rooms.findById(roomId).orElseThrow(RoomNotFoundException::new);
        User user = users.findById(r.userId()).orElseThrow(UserNotFoundException::new);

        if (room.getStatus() != RoomStatus.CLOSED) {
            throw new InvalidRatingException("Room can be rated only after it is closed");
        }
        if (!participants.existsByRoomIdAndUserId(roomId, r.userId())) {
            throw new InvalidRatingException("Only participants can rate the room");
        }
        if (ratings.existsByRoomIdAndUserId(roomId, r.userId())) {
            throw new DuplicateRatingException();
        }

        Rating rating = new Rating();
        rating.setRoom(room);
        rating.setUser(user);
        rating.setScore(r.score());
        rating.setComment(r.comment() == null || r.comment().isBlank() ? null : r.comment().trim());
        try {
            return RatingResponse.from(ratings.saveAndFlush(rating));
        } catch (DataIntegrityViolationException e) {
            // Two requests at the same time: the database unique constraint stops the second one
            throw new DuplicateRatingException();
        }
    }
}

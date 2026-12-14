package hr.algebra.exception;

// Only participants of a room can open its record (403)
public class NotRoomParticipantException extends RuntimeException {
    public NotRoomParticipantException() {
        super("Only participants of this room can see its record");
    }
}

package hr.algebra.exception;

// Invalid study group invitation (400)
public class StudyGroupInvitationException extends RuntimeException {
    public StudyGroupInvitationException(String message) {
        super(message);
    }
}

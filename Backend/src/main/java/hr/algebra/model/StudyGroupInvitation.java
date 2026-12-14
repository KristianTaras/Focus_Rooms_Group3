package hr.algebra.model;

import jakarta.persistence.*;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import java.time.Instant;
import java.util.Objects;

// Invitation to study together, sent to a recommended user (G3FR-369, US-10).
// Reuses the invitation mechanism from US-15: the same statuses, accept/reject flow and notification channel.
@Entity
@Table(name = "study_group_invitations")
public class StudyGroupInvitation {

    public static final int MAX_MESSAGE_LENGTH = 200;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "sender_id")
    @OnDelete(action = OnDeleteAction.CASCADE)
    private User sender;

    @ManyToOne(optional = false)
    @JoinColumn(name = "recipient_id")
    @OnDelete(action = OnDeleteAction.CASCADE)
    private User recipient;

    @Column(length = MAX_MESSAGE_LENGTH)
    private String message;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private InvitationStatus status = InvitationStatus.PENDING;

    @Column(nullable = false)
    private Instant createdAt;

    private Instant respondedAt;

    protected StudyGroupInvitation() {}

    // Objects are created only through the Builder, so an invitation is never half-filled
    private StudyGroupInvitation(Builder builder) {
        this.sender = builder.sender;
        this.recipient = builder.recipient;
        this.message = builder.message;
        this.createdAt = builder.sentAt;
    }

    public static Builder builder() {
        return new Builder();
    }

    public void accept(Instant now) {
        requirePending();
        status = InvitationStatus.ACCEPTED;
        respondedAt = now;
    }

    public void reject(Instant now) {
        requirePending();
        status = InvitationStatus.REJECTED;
        respondedAt = now;
    }

    private void requirePending() {
        if (status != InvitationStatus.PENDING) {
            throw new IllegalStateException("Invitation is no longer pending");
        }
    }

    public Long getId() { return id; }
    public User getSender() { return sender; }
    public User getRecipient() { return recipient; }
    public String getMessage() { return message; }
    public InvitationStatus getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getRespondedAt() { return respondedAt; }

    // Design pattern: Builder (creational) – Grga (G3FR-369).
    // An invitation has required parts (sender, recipient, time) and an optional message.
    // Instead of a constructor with four arguments where it is easy to swap sender and recipient,
    // every part is set by a named step, and build() checks all rules in one place.
    public static final class Builder {

        private User sender;
        private User recipient;
        private String message;
        private Instant sentAt;

        private Builder() {}

        public Builder from(User sender) {
            this.sender = sender;
            return this;
        }

        public Builder to(User recipient) {
            this.recipient = recipient;
            return this;
        }

        public Builder message(String message) {
            this.message = message;
            return this;
        }

        public Builder sentAt(Instant sentAt) {
            this.sentAt = sentAt;
            return this;
        }

        public StudyGroupInvitation build() {
            Objects.requireNonNull(sender, "sender is required");
            Objects.requireNonNull(recipient, "recipient is required");
            Objects.requireNonNull(sentAt, "sentAt is required");
            if (Objects.equals(sender.getId(), recipient.getId())) {
                throw new IllegalArgumentException("You cannot invite yourself");
            }
            if (message != null) {
                message = message.trim();
                if (message.isEmpty()) {
                    message = null;
                } else if (message.length() > MAX_MESSAGE_LENGTH) {
                    throw new IllegalArgumentException("Message is too long");
                }
            }
            return new StudyGroupInvitation(this);
        }
    }
}

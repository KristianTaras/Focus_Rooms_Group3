package hr.algebra.model;

import jakarta.persistence.*;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import java.time.Instant;

// Invitation of one friend to a room, sent automatically when the host creates the room (G3FR-371)
@Entity
@Table(name = "room_invitations",
        uniqueConstraints = @UniqueConstraint(columnNames = {"room_id", "recipient_id"}))
public class RoomInvitation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "room_id")
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Room room;

    @ManyToOne(optional = false)
    @JoinColumn(name = "recipient_id")
    @OnDelete(action = OnDeleteAction.CASCADE)
    private User recipient;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private InvitationStatus status = InvitationStatus.PENDING;

    @Column(nullable = false)
    private Instant createdAt;

    private Instant respondedAt;

    protected RoomInvitation() {}

    public RoomInvitation(Room room, User recipient, Instant now) {
        this.room = room;
        this.recipient = recipient;
        this.createdAt = now;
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
    public Room getRoom() { return room; }
    public User getRecipient() { return recipient; }
    public InvitationStatus getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getRespondedAt() { return respondedAt; }
}

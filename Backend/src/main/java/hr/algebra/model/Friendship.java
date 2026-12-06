package hr.algebra.model;

import jakarta.persistence.*;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import java.time.Instant;

// Friend request from requester to addressee; ACCEPTED means they are friends.
// Allowed transitions: PENDING -> ACCEPTED, PENDING -> REJECTED, REJECTED -> PENDING (sent again)
@Entity
@Table(name = "friendships",
        uniqueConstraints = @UniqueConstraint(columnNames = {"requester_id", "addressee_id"}))
public class Friendship {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "requester_id")
    @OnDelete(action = OnDeleteAction.CASCADE)
    private User requester;

    @ManyToOne(optional = false)
    @JoinColumn(name = "addressee_id")
    @OnDelete(action = OnDeleteAction.CASCADE)
    private User addressee;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private FriendshipStatus status = FriendshipStatus.PENDING;

    @Column(nullable = false)
    private Instant createdAt;

    private Instant respondedAt;

    protected Friendship() {}

    public Friendship(User requester, User addressee, Instant now) {
        this.requester = requester;
        this.addressee = addressee;
        this.createdAt = now;
    }

    public void accept(Instant now) {
        requirePending();
        status = FriendshipStatus.ACCEPTED;
        respondedAt = now;
    }

    public void reject(Instant now) {
        requirePending();
        status = FriendshipStatus.REJECTED;
        respondedAt = now;
    }

    public void resend(Instant now) {
        if (status != FriendshipStatus.REJECTED) {
            throw new IllegalStateException("Only a rejected friend request can be sent again");
        }
        status = FriendshipStatus.PENDING;
        createdAt = now;
        respondedAt = null;
    }

    private void requirePending() {
        if (status != FriendshipStatus.PENDING) {
            throw new IllegalStateException("Friend request is no longer pending");
        }
    }

    public boolean isBetween(Long userA, Long userB) {
        return (requester.getId().equals(userA) && addressee.getId().equals(userB))
                || (requester.getId().equals(userB) && addressee.getId().equals(userA));
    }

    public Long getId() { return id; }
    public User getRequester() { return requester; }
    public User getAddressee() { return addressee; }
    public FriendshipStatus getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getRespondedAt() { return respondedAt; }
}

package hr.algebra.model;

import jakarta.persistence.*;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import java.time.Instant;

@Entity
@Table(name = "shared_notes",
        uniqueConstraints = @UniqueConstraint(columnNames = {"room_id", "shared_with_id"}))
public class SharedNote {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "room_id")
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Room room;

    @ManyToOne(optional = false)
    @JoinColumn(name = "shared_by_id")
    @OnDelete(action = OnDeleteAction.CASCADE)
    private User sharedBy;

    @ManyToOne(optional = false)
    @JoinColumn(name = "shared_with_id")
    @OnDelete(action = OnDeleteAction.CASCADE)
    private User sharedWith;

    @Column(nullable = false, length = 10)
    private String format;

    @Column(nullable = false)
    private Instant sharedAt;

    protected SharedNote() {}

    public SharedNote(Room room, User sharedBy, User sharedWith, String format, Instant sharedAt) {
        this.room = room;
        this.sharedBy = sharedBy;
        this.sharedWith = sharedWith;
        this.format = format;
        this.sharedAt = sharedAt;
    }

    public Long getId() { return id; }
    public Room getRoom() { return room; }
    public User getSharedBy() { return sharedBy; }
    public User getSharedWith() { return sharedWith; }
    public String getFormat() { return format; }
    public Instant getSharedAt() { return sharedAt; }
}

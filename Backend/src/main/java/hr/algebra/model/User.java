package hr.algebra.model;

import jakarta.persistence.*;
import org.hibernate.annotations.ColumnDefault;

@Entity
@Table(name = "users")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(nullable = false)
    private String username;

    @Column(nullable = false)
    private String passwordHash;

    // Default in the database too, so existing rows get ACTIVE when the column is added (G3FR-363)
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @ColumnDefault("'ACTIVE'")
    private AccountStatus status = AccountStatus.ACTIVE;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @ColumnDefault("'USER'")
    private UserRole role = UserRole.USER;

    public UserRole getRole() { return role; }
    public void setRole(UserRole role) { this.role = role; }

    public Long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }

    public AccountStatus getStatus() { return status; }

    public boolean isActive() { return status == AccountStatus.ACTIVE; }

    public void deactivate() {
        if (status != AccountStatus.ACTIVE) {
            throw new IllegalStateException("Only an active account can be deactivated");
        }
        status = AccountStatus.DEACTIVATED;
    }

    public void reactivate() {
        if (status != AccountStatus.DEACTIVATED) {
            throw new IllegalStateException("Only a deactivated account can be reactivated");
        }
        status = AccountStatus.ACTIVE;
    }

    // Removes personal data from the row; the id stays so rooms, ratings and messages still point to it
    public void anonymize() {
        if (status == AccountStatus.DELETED) {
            throw new IllegalStateException("Account is already deleted");
        }
        email = "deleted-" + id + "@deleted.focusrooms";
        username = "deleted_user_" + id;
        passwordHash = "!deleted";
        status = AccountStatus.DELETED;
    }
}





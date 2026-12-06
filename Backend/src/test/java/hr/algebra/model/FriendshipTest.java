package hr.algebra.model;

import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

// QA (G3FR-364): every allowed and forbidden status transition of a friend request
class FriendshipTest {

    private static final Instant T0 = Instant.parse("2026-12-06T10:00:00Z");
    private static final Instant T1 = Instant.parse("2026-12-06T11:00:00Z");

    private Friendship pending() {
        return new Friendship(new User(), new User(), T0);
    }

    @Test
    void newRequest_isPending() {
        Friendship f = pending();

        assertThat(f.getStatus()).isEqualTo(FriendshipStatus.PENDING);
        assertThat(f.getCreatedAt()).isEqualTo(T0);
        assertThat(f.getRespondedAt()).isNull();
    }

    @Test
    void pending_toAccepted() {
        Friendship f = pending();

        f.accept(T1);

        assertThat(f.getStatus()).isEqualTo(FriendshipStatus.ACCEPTED);
        assertThat(f.getRespondedAt()).isEqualTo(T1);
    }

    @Test
    void pending_toRejected() {
        Friendship f = pending();

        f.reject(T1);

        assertThat(f.getStatus()).isEqualTo(FriendshipStatus.REJECTED);
        assertThat(f.getRespondedAt()).isEqualTo(T1);
    }

    @Test
    void rejected_canBeSentAgain() {
        Friendship f = pending();
        f.reject(T1);

        f.resend(T1);

        assertThat(f.getStatus()).isEqualTo(FriendshipStatus.PENDING);
        assertThat(f.getRespondedAt()).isNull();
    }

    @Test
    void accepted_cannotBeAcceptedRejectedOrResent() {
        Friendship f = pending();
        f.accept(T1);

        assertThatThrownBy(() -> f.accept(T1)).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> f.reject(T1)).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> f.resend(T1)).isInstanceOf(IllegalStateException.class);
        assertThat(f.getStatus()).isEqualTo(FriendshipStatus.ACCEPTED);
    }

    @Test
    void rejected_cannotBeAcceptedOrRejectedAgain() {
        Friendship f = pending();
        f.reject(T1);

        assertThatThrownBy(() -> f.accept(T1)).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> f.reject(T1)).isInstanceOf(IllegalStateException.class);
        assertThat(f.getStatus()).isEqualTo(FriendshipStatus.REJECTED);
    }

    @Test
    void pending_cannotBeResent() {
        assertThatThrownBy(() -> pending().resend(T1)).isInstanceOf(IllegalStateException.class);
    }
}

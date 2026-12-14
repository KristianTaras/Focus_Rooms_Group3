package hr.algebra.model;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class UserAccountStatusTest {

    private User user() {
        User user = new User();
        user.setId(5L);
        user.setEmail("emma.wilson@example.com");
        user.setUsername("emma_w");
        user.setPasswordHash("hash");
        return user;
    }

    @Test
    void newUser_isActive() {
        assertThat(user().getStatus()).isEqualTo(AccountStatus.ACTIVE);
        assertThat(user().isActive()).isTrue();
    }

    @Test
    void active_toDeactivated_toActive() {
        User user = user();

        user.deactivate();
        assertThat(user.getStatus()).isEqualTo(AccountStatus.DEACTIVATED);

        user.reactivate();
        assertThat(user.getStatus()).isEqualTo(AccountStatus.ACTIVE);
    }

    @Test
    void anonymize_removesPersonalDataAndKeepsId() {
        User user = user();

        user.anonymize();

        assertThat(user.getId()).isEqualTo(5L);
        assertThat(user.getStatus()).isEqualTo(AccountStatus.DELETED);
        assertThat(user.getEmail()).isEqualTo("deleted-5@deleted.focusrooms");
        assertThat(user.getUsername()).isEqualTo("deleted_user_5");
        assertThat(user.getPasswordHash()).isEqualTo("!deleted");
    }

    @Test
    void deactivatedAccount_canAlsoBeDeleted() {
        User user = user();
        user.deactivate();

        user.anonymize();

        assertThat(user.getStatus()).isEqualTo(AccountStatus.DELETED);
    }

    @Test
    void forbiddenTransitions_throw() {
        User active = user();
        assertThatThrownBy(active::reactivate).isInstanceOf(IllegalStateException.class);

        User deactivated = user();
        deactivated.deactivate();
        assertThatThrownBy(deactivated::deactivate).isInstanceOf(IllegalStateException.class);

        User deleted = user();
        deleted.anonymize();
        assertThatThrownBy(deleted::anonymize).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(deleted::deactivate).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(deleted::reactivate).isInstanceOf(IllegalStateException.class);
    }
}

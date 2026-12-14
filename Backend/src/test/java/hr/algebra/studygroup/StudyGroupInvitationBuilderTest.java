package hr.algebra.studygroup;

import hr.algebra.model.InvitationStatus;
import hr.algebra.model.StudyGroupInvitation;
import hr.algebra.model.User;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

// Unit tests (G3FR-369) for the Builder: every rule is checked in build()
class StudyGroupInvitationBuilderTest {

    private static final Instant NOW = Instant.parse("2026-12-14T18:00:00Z");

    private static User user(long id) {
        User u = new User();
        u.setId(id);
        u.setUsername("user" + id);
        return u;
    }

    @Test
    void buildsPendingInvitationStepByStep() {
        StudyGroupInvitation invitation = StudyGroupInvitation.builder()
                .from(user(1)).to(user(2)).message("  Učimo zajedno?  ").sentAt(NOW).build();

        assertThat(invitation.getSender().getId()).isEqualTo(1L);
        assertThat(invitation.getRecipient().getId()).isEqualTo(2L);
        assertThat(invitation.getMessage()).isEqualTo("Učimo zajedno?");
        assertThat(invitation.getStatus()).isEqualTo(InvitationStatus.PENDING);
        assertThat(invitation.getCreatedAt()).isEqualTo(NOW);
    }

    @Test
    void messageIsOptionalAndBlankBecomesNull() {
        assertThat(StudyGroupInvitation.builder().from(user(1)).to(user(2)).sentAt(NOW).build().getMessage()).isNull();
        assertThat(StudyGroupInvitation.builder().from(user(1)).to(user(2)).message("   ").sentAt(NOW).build()
                .getMessage()).isNull();
    }

    @Test
    void requiredPartsMustBeSet() {
        assertThatThrownBy(() -> StudyGroupInvitation.builder().to(user(2)).sentAt(NOW).build())
                .isInstanceOf(NullPointerException.class).hasMessage("sender is required");
        assertThatThrownBy(() -> StudyGroupInvitation.builder().from(user(1)).sentAt(NOW).build())
                .isInstanceOf(NullPointerException.class).hasMessage("recipient is required");
        assertThatThrownBy(() -> StudyGroupInvitation.builder().from(user(1)).to(user(2)).build())
                .isInstanceOf(NullPointerException.class).hasMessage("sentAt is required");
    }

    @Test
    void cannotInviteYourself() {
        assertThatThrownBy(() -> StudyGroupInvitation.builder().from(user(1)).to(user(1)).sentAt(NOW).build())
                .isInstanceOf(IllegalArgumentException.class).hasMessage("You cannot invite yourself");
    }

    @Test
    void messageLongerThan200CharactersIsRejected() {
        String ok = "x".repeat(200);
        assertThat(StudyGroupInvitation.builder().from(user(1)).to(user(2)).message(ok).sentAt(NOW).build()
                .getMessage()).hasSize(200);
        assertThatThrownBy(() -> StudyGroupInvitation.builder().from(user(1)).to(user(2))
                .message(ok + "x").sentAt(NOW).build())
                .isInstanceOf(IllegalArgumentException.class).hasMessage("Message is too long");
    }
}

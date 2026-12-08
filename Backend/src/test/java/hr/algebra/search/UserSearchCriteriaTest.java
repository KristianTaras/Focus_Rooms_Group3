package hr.algebra.search;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

// Unit tests (G3FR-365): cleaning up search parameters
class UserSearchCriteriaTest {

    @Test
    void trimsTextAndTurnsBlankIntoNull() {
        UserSearchCriteria c = UserSearchCriteria.of(1L, "  ana  ", "   ", null, null, null, null);

        assertThat(c.query()).isEqualTo("ana");
        assertThat(c.studyProgram()).isNull();
    }

    @Test
    void usesDefaultsWhenPageAndSizeAreMissing() {
        UserSearchCriteria c = UserSearchCriteria.of(1L, null, null, null, null, null, null);

        assertThat(c.page()).isZero();
        assertThat(c.size()).isEqualTo(UserSearchCriteria.DEFAULT_SIZE);
    }

    @Test
    void keepsPageAndSizeInsideAllowedRange() {
        assertThat(UserSearchCriteria.of(1L, null, null, null, null, -1, 999).page()).isZero();
        assertThat(UserSearchCriteria.of(1L, null, null, null, null, 0, 999).size())
                .isEqualTo(UserSearchCriteria.MAX_SIZE);
        assertThat(UserSearchCriteria.of(1L, null, null, null, null, 0, 0).size()).isEqualTo(1);
    }
}

package hr.algebra.dto;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Set;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

class ProfileRequestValidationTest {

    private static ValidatorFactory factory;
    private static Validator validator;

    @BeforeAll
    static void setUpValidator() {
        factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @AfterAll
    static void closeValidator() {
        factory.close();
    }

    private ProfileRequest valid() {
        return new ProfileRequest("Emma", "Wilson", "Software Engineering", 2, Set.of(1L));
    }

    private Set<String> invalidFields(ProfileRequest request) {
        return validator.validate(request).stream()
                .map(ConstraintViolation::getPropertyPath)
                .map(Object::toString)
                .collect(Collectors.toSet());
    }

    @Test
    void validRequest_hasNoViolations() {
        assertThat(validator.validate(valid())).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   "})
    void blankFirstName_isRejected(String value) {
        ProfileRequest r = new ProfileRequest(value, "Wilson", "Software Engineering", 2, Set.of(1L));
        assertThat(invalidFields(r)).containsExactly("firstName");
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   "})
    void blankLastName_isRejected(String value) {
        ProfileRequest r = new ProfileRequest("Emma", value, "Software Engineering", 2, Set.of(1L));
        assertThat(invalidFields(r)).containsExactly("lastName");
    }

    @Test
    void missingStudyProgram_isRejected() {
        ProfileRequest r = new ProfileRequest("Emma", "Wilson", null, 2, Set.of(1L));
        assertThat(invalidFields(r)).containsExactly("studyProgram");
    }

    @Test
    void tooLongNames_areRejected() {
        String tooLong = "a".repeat(101);
        ProfileRequest r = new ProfileRequest(tooLong, tooLong, tooLong, 2, Set.of(1L));
        assertThat(invalidFields(r)).containsExactlyInAnyOrder("firstName", "lastName", "studyProgram");
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, 0, 6, 100})
    void studyYearOutsideRange_isRejected(int year) {
        ProfileRequest r = new ProfileRequest("Emma", "Wilson", "Software Engineering", year, Set.of(1L));
        assertThat(invalidFields(r)).containsExactly("studyYear");
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 2, 3, 4, 5})
    void studyYearInsideRange_isAccepted(int year) {
        ProfileRequest r = new ProfileRequest("Emma", "Wilson", "Software Engineering", year, Set.of(1L));
        assertThat(validator.validate(r)).isEmpty();
    }

    @Test
    void missingStudyYear_isRejected() {
        ProfileRequest r = new ProfileRequest("Emma", "Wilson", "Software Engineering", null, Set.of(1L));
        assertThat(invalidFields(r)).containsExactly("studyYear");
    }

    @Test
    void emptyOrMissingSubjects_areRejected() {
        ProfileRequest empty = new ProfileRequest("Emma", "Wilson", "Software Engineering", 2, Set.of());
        ProfileRequest missing = new ProfileRequest("Emma", "Wilson", "Software Engineering", 2, null);

        assertThat(invalidFields(empty)).containsExactly("subjectIds");
        assertThat(invalidFields(missing)).containsExactly("subjectIds");
    }

    @Test
    void severalInvalidFields_areAllReported() {
        ProfileRequest r = new ProfileRequest("", "", "", 0, Set.of());
        assertThat(invalidFields(r))
                .containsExactlyInAnyOrder("firstName", "lastName", "studyProgram", "studyYear", "subjectIds");
    }
}

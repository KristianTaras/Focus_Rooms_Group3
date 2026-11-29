package hr.algebra.controller;

import hr.algebra.model.Profile;
import hr.algebra.model.User;
import hr.algebra.repository.ProfileRepository;
import hr.algebra.repository.SubjectRepository;
import hr.algebra.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.support.TransactionTemplate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// QA tests (G3FR-210): validation and saving of the profile through the HTTP API
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ProfileSavingIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private UserRepository userRepository;
    @Autowired private ProfileRepository profileRepository;
    @Autowired private SubjectRepository subjectRepository;
    @Autowired private TransactionTemplate transactionTemplate;

    private Long userId;
    private Long otherUserId;
    private Long mathId;
    private Long databasesId;

    @BeforeEach
    void setUp() {
        profileRepository.deleteAll();
        userRepository.deleteAll();
        userId = saveUser("emma.wilson@example.com", "emma_w");
        otherUserId = saveUser("james.carter@example.com", "james_c");
        mathId = subjectRepository.findByName("Matematika 1").orElseThrow().getId();
        databasesId = subjectRepository.findByName("Baze podataka").orElseThrow().getId();
    }

    @AfterEach
    void tearDown() {
        profileRepository.deleteAll();
        userRepository.deleteAll();
    }

    private Long saveUser(String email, String username) {
        User user = new User();
        user.setEmail(email);
        user.setUsername(username);
        user.setPasswordHash("hash");
        return userRepository.save(user).getId();
    }

    private ResultActions save(Long id, String body) throws Exception {
        return mockMvc.perform(put("/api/users/" + id + "/profile")
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private String body(String firstName, String lastName, String program, String year, String subjects) {
        return """
                {"firstName":"%s","lastName":"%s","studyProgram":"%s","studyYear":%s,"subjectIds":%s}"""
                .formatted(firstName, lastName, program, year, subjects);
    }

    // ---------- validation ----------

    @Test
    void blankFields_returnErrorsForEachField() throws Exception {
        save(userId, body("", " ", "", "2", "[" + mathId + "]"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.firstName").exists())
                .andExpect(jsonPath("$.lastName").exists())
                .andExpect(jsonPath("$.studyProgram").exists());

        assertThat(profileRepository.count()).isZero();
    }

    @Test
    void yearBelowOrAboveRange_isRejected() throws Exception {
        save(userId, body("Emma", "Wilson", "Software Engineering", "0", "[" + mathId + "]"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.studyYear").value("Study year must be between 1 and 5"));
        save(userId, body("Emma", "Wilson", "Software Engineering", "6", "[" + mathId + "]"))
                .andExpect(status().isBadRequest());

        assertThat(profileRepository.count()).isZero();
    }

    @Test
    void missingYear_isRejected() throws Exception {
        save(userId, body("Emma", "Wilson", "Software Engineering", "null", "[" + mathId + "]"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.studyYear").exists());
    }

    @Test
    void emptySubjectList_isRejected() throws Exception {
        save(userId, body("Emma", "Wilson", "Software Engineering", "2", "[]"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.subjectIds").value("Select at least one subject"));
    }

    @Test
    void malformedJson_returns400() throws Exception {
        save(userId, "{ not json").andExpect(status().isBadRequest());
    }

    @Test
    void invalidRequest_doesNotChangeExistingProfile() throws Exception {
        save(userId, body("Emma", "Wilson", "Software Engineering", "2", "[" + mathId + "]"))
                .andExpect(status().isOk());

        save(userId, body("Changed", "Name", "Software Engineering", "9", "[" + mathId + "]"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get("/api/users/" + userId + "/profile"))
                .andExpect(jsonPath("$.firstName").value("Emma"))
                .andExpect(jsonPath("$.studyYear").value(2));
    }

    // ---------- saving ----------

    @Test
    void savedValues_areTrimmed() throws Exception {
        save(userId, body("  Emma ", " Wilson  ", " Software Engineering ", "2", "[" + mathId + "]"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.firstName").value("Emma"))
                .andExpect(jsonPath("$.lastName").value("Wilson"))
                .andExpect(jsonPath("$.studyProgram").value("Software Engineering"));
    }

    @Test
    void severalSubjects_areSavedAndReturnedSortedById() throws Exception {
        save(userId, body("Emma", "Wilson", "Software Engineering", "2",
                "[" + databasesId + "," + mathId + "]"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.subjectIds", hasSize(2)))
                .andExpect(jsonPath("$.subjectIds[0]").value(Math.min(mathId, databasesId)))
                .andExpect(jsonPath("$.subjectIds[1]").value(Math.max(mathId, databasesId)));
    }

    @Test
    void updatingProfile_replacesSubjectsAndKeepsSingleProfile() throws Exception {
        save(userId, body("Emma", "Wilson", "Software Engineering", "2", "[" + mathId + "]"))
                .andExpect(status().isOk());
        save(userId, body("Emma", "Wilson", "Software Engineering", "3", "[" + databasesId + "]"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/users/" + userId + "/profile"))
                .andExpect(jsonPath("$.studyYear").value(3))
                .andExpect(jsonPath("$.subjectIds", hasSize(1)))
                .andExpect(jsonPath("$.subjectIds[0]").value(databasesId));
        assertThat(profileRepository.count()).isEqualTo(1);
    }

    @Test
    void profile_isStoredInDatabaseWithSelectedSubjects() throws Exception {
        save(userId, body("Emma", "Wilson", "Software Engineering", "4",
                "[" + mathId + "," + databasesId + "]")).andExpect(status().isOk());

        transactionTemplate.executeWithoutResult(tx -> {
            Profile stored = profileRepository.findById(userId).orElseThrow();
            assertThat(stored.getStudyYear()).isEqualTo(4);
            assertThat(stored.getSubjects()).extracting("name")
                    .containsExactlyInAnyOrder("Matematika 1", "Baze podataka");
        });
    }

    @Test
    void profiles_ofDifferentUsers_areIndependent() throws Exception {
        save(userId, body("Emma", "Wilson", "Software Engineering", "2", "[" + mathId + "]"))
                .andExpect(status().isOk());
        save(otherUserId, body("James", "Carter", "Computing", "5", "[" + databasesId + "]"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/users/" + userId + "/profile"))
                .andExpect(jsonPath("$.firstName").value("Emma"))
                .andExpect(jsonPath("$.subjectIds[0]").value(mathId));
        mockMvc.perform(get("/api/users/" + otherUserId + "/profile"))
                .andExpect(jsonPath("$.firstName").value("James"))
                .andExpect(jsonPath("$.subjectIds[0]").value(databasesId));
    }

    @Test
    void deletedSubjectSelection_doesNotDeleteTheSubjectItself() throws Exception {
        save(userId, body("Emma", "Wilson", "Software Engineering", "2", "[" + mathId + "]"))
                .andExpect(status().isOk());
        save(userId, body("Emma", "Wilson", "Software Engineering", "2", "[" + databasesId + "]"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/subjects")).andExpect(jsonPath("$", hasSize(12)));
    }
}

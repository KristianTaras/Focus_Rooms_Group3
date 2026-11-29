package hr.algebra.controller;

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

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ProfileIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private UserRepository userRepository;
    @Autowired private ProfileRepository profileRepository;
    @Autowired private SubjectRepository subjectRepository;

    private Long userId;

    @BeforeEach
    void setUp() {
        profileRepository.deleteAll();
        User user = new User();
        user.setEmail("emma.wilson@example.com");
        user.setUsername("emma_w");
        user.setPasswordHash("hash");
        userId = userRepository.save(user).getId();
    }

    @AfterEach
    void tearDown() {
        profileRepository.deleteAll();
        userRepository.deleteAll();
    }

    private String json(int year, String subjectIds) {
        return """
                {"firstName":"Emma","lastName":"Wilson","studyProgram":"Software Engineering",
                 "studyYear":%d,"subjectIds":%s}""".formatted(year, subjectIds);
    }

    private ResultActions save(Long id, String body) throws Exception {
        return mockMvc.perform(put("/api/users/" + id + "/profile")
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private Long firstSubjectId() {
        return subjectRepository.findByName("Matematika 1").orElseThrow().getId();
    }

    @Test
    void subjects_returnsSeededList() throws Exception {
        mockMvc.perform(get("/api/subjects"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(12)))
                .andExpect(jsonPath("$[0].name").value("Matematika 1"));
    }

    @Test
    void saveProfile_thenGetReturnsSavedData() throws Exception {
        Long subjectId = firstSubjectId();

        save(userId, json(2, "[" + subjectId + "]"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.firstName").value("Emma"))
                .andExpect(jsonPath("$.subjectIds[0]").value(subjectId));

        mockMvc.perform(get("/api/users/" + userId + "/profile"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value(userId))
                .andExpect(jsonPath("$.studyProgram").value("Software Engineering"))
                .andExpect(jsonPath("$.studyYear").value(2));
    }

    @Test
    void saveProfile_twiceUpdatesInsteadOfDuplicating() throws Exception {
        Long subjectId = firstSubjectId();
        save(userId, json(1, "[" + subjectId + "]")).andExpect(status().isOk());
        save(userId, json(3, "[" + subjectId + "]")).andExpect(status().isOk());

        mockMvc.perform(get("/api/users/" + userId + "/profile"))
                .andExpect(jsonPath("$.studyYear").value(3));
    }

    @Test
    void saveProfile_withInvalidYear_returns400() throws Exception {
        save(userId, json(9, "[" + firstSubjectId() + "]"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.studyYear").exists());
    }

    @Test
    void saveProfile_withoutSubjects_returns400() throws Exception {
        save(userId, json(2, "[]"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.subjectIds").exists());
    }

    @Test
    void saveProfile_withUnknownSubject_returns400() throws Exception {
        save(userId, json(2, "[999999]"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Unknown subject selected"));
    }

    @Test
    void saveProfile_forUnknownUser_returns404() throws Exception {
        save(999999L, json(2, "[" + firstSubjectId() + "]"))
                .andExpect(status().isNotFound());
    }

    @Test
    void getProfile_withoutProfile_returns404() throws Exception {
        mockMvc.perform(get("/api/users/" + userId + "/profile"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("Profile not found"));
    }
}

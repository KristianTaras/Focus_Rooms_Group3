package hr.algebra.controller;

import hr.algebra.model.User;
import hr.algebra.repository.UserRepository;
import hr.algebra.repository.UserSettingsRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestPropertySource(properties = "rooms.scheduler.enabled=false")
class VisibilityIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private UserRepository userRepository;
    @Autowired private UserSettingsRepository settingsRepository;

    private Long userId;

    @BeforeEach
    void setUp() {
        settingsRepository.deleteAll();
        User user = new User();
        user.setEmail("visibility.user@example.com");
        user.setUsername("visibility_user");
        user.setPasswordHash("hash");
        userId = userRepository.save(user).getId();
    }

    @AfterEach
    void tearDown() {
        settingsRepository.deleteAll();
        userRepository.deleteById(userId);
    }

    private ResultActions set(Long id, String body) throws Exception {
        return mockMvc.perform(put("/api/users/" + id + "/visibility")
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    @Test
    void newUser_isPublicByDefault() throws Exception {
        mockMvc.perform(get("/api/users/" + userId + "/visibility"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.visibility").value("PUBLIC"));
    }

    @Test
    void settingPrivate_isSaved() throws Exception {
        set(userId, "{\"visibility\":\"PRIVATE\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.visibility").value("PRIVATE"));

        mockMvc.perform(get("/api/users/" + userId + "/visibility"))
                .andExpect(jsonPath("$.visibility").value("PRIVATE"));
    }

    @Test
    void switchingBackToPublic_keepsOneSettingsRow() throws Exception {
        set(userId, "{\"visibility\":\"PRIVATE\"}").andExpect(status().isOk());
        set(userId, "{\"visibility\":\"PUBLIC\"}").andExpect(status().isOk());

        mockMvc.perform(get("/api/users/" + userId + "/visibility"))
                .andExpect(jsonPath("$.visibility").value("PUBLIC"));
        org.assertj.core.api.Assertions.assertThat(settingsRepository.count()).isEqualTo(1);
    }

    @Test
    void unknownValue_isRejected() throws Exception {
        set(userId, "{\"visibility\":\"FRIENDS\"}").andExpect(status().isBadRequest());
    }

    @Test
    void missingValue_isRejected() throws Exception {
        set(userId, "{}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.visibility").exists());
    }

    @Test
    void unknownUser_returns404() throws Exception {
        mockMvc.perform(get("/api/users/999999/visibility")).andExpect(status().isNotFound());
        set(999999L, "{\"visibility\":\"PRIVATE\"}").andExpect(status().isNotFound());
    }
}

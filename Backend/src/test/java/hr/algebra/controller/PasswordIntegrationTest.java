package hr.algebra.controller;

import hr.algebra.model.User;
import hr.algebra.repository.ProfileRepository;
import hr.algebra.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class PasswordIntegrationTest {

    private static final String OLD = "Sunflower#482";
    private static final String NEW = "Maple!Leaf93";

    @Autowired private MockMvc mockMvc;
    @Autowired private UserRepository userRepository;
    @Autowired private ProfileRepository profileRepository;
    @Autowired private PasswordEncoder encoder;

    private Long userId;

    @BeforeEach
    void setUp() {
        profileRepository.deleteAll();
        userRepository.deleteAll();
        User user = new User();
        user.setEmail("emma.wilson@example.com");
        user.setUsername("emma_w");
        user.setPasswordHash(encoder.encode(OLD));
        userId = userRepository.save(user).getId();
    }

    @AfterEach
    void tearDown() {
        userRepository.deleteAll();
    }

    private ResultActions change(Long id, String current, String next) throws Exception {
        return mockMvc.perform(put("/api/users/" + id + "/password")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"currentPassword\":\"%s\",\"newPassword\":\"%s\"}".formatted(current, next)));
    }

    private ResultActions login(String password) throws Exception {
        return mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"emma.wilson@example.com\",\"password\":\"%s\"}".formatted(password)));
    }

    @Test
    void changePassword_thenLoginWorksOnlyWithNewPassword() throws Exception {
        change(userId, OLD, NEW).andExpect(status().isNoContent());

        login(NEW).andExpect(status().isOk());
        login(OLD).andExpect(status().isUnauthorized());
    }

    @Test
    void newPassword_isStoredHashed() throws Exception {
        change(userId, OLD, NEW).andExpect(status().isNoContent());

        String hash = userRepository.findById(userId).orElseThrow().getPasswordHash();
        assertThat(hash).isNotEqualTo(NEW);
        assertThat(encoder.matches(NEW, hash)).isTrue();
    }

    @Test
    void wrongCurrentPassword_returns400AndKeepsOldPassword() throws Exception {
        change(userId, "WrongPass#1", NEW)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Current password is incorrect"));

        login(OLD).andExpect(status().isOk());
    }

    @Test
    void samePassword_returns400() throws Exception {
        change(userId, OLD, OLD)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("New password must be different from the current one"));
    }

    @Test
    void tooShortNewPassword_returns400() throws Exception {
        change(userId, OLD, "short")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.newPassword").exists());

        login(OLD).andExpect(status().isOk());
    }

    @Test
    void blankCurrentPassword_returns400() throws Exception {
        change(userId, "", NEW)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.currentPassword").exists());
    }

    @Test
    void unknownUser_returns404() throws Exception {
        change(999999L, OLD, NEW).andExpect(status().isNotFound());
    }
}

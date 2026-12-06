package hr.algebra.controller;

import hr.algebra.image.ImageValidator;
import hr.algebra.image.TestImages;
import hr.algebra.model.User;
import hr.algebra.repository.ProfileImageRepository;
import hr.algebra.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpMethod;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// QA tests (G3FR-362): uploading valid and invalid profile images
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestPropertySource(properties = "rooms.scheduler.enabled=false")
class AvatarIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private UserRepository userRepository;
    @Autowired private ProfileImageRepository imageRepository;

    private Long userId;

    @BeforeEach
    void setUp() {
        imageRepository.deleteAll();
        User user = new User();
        user.setEmail("avatar.user@example.com");
        user.setUsername("avatar_user");
        user.setPasswordHash("hash");
        userId = userRepository.save(user).getId();
    }

    @AfterEach
    void tearDown() {
        imageRepository.deleteAll();
        userRepository.deleteById(userId);
    }

    private ResultActions upload(Long id, String name, String contentType, byte[] bytes) throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", name, contentType, bytes);
        return mockMvc.perform(multipart(HttpMethod.PUT, "/api/users/" + id + "/avatar").file(file));
    }

    @Test
    void uploadPng_thenGetReturnsSameImage() throws Exception {
        upload(userId, "me.png", "image/png", TestImages.png())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.contentType").value("image/png"))
                .andExpect(jsonPath("$.size").value(TestImages.png().length));

        mockMvc.perform(get("/api/users/" + userId + "/avatar"))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "image/png"))
                .andExpect(content().bytes(TestImages.png()));
    }

    @Test
    void allDiscordLikeFormats_areAccepted() throws Exception {
        upload(userId, "a.jpg", "image/jpeg", TestImages.jpeg()).andExpect(status().isOk());
        upload(userId, "a.gif", "image/gif", TestImages.gif()).andExpect(status().isOk());
        upload(userId, "a.webp", "image/webp", TestImages.webp())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.contentType").value("image/webp"));
    }

    @Test
    void newUpload_replacesOldImage() throws Exception {
        upload(userId, "a.png", "image/png", TestImages.png()).andExpect(status().isOk());
        upload(userId, "b.gif", "image/gif", TestImages.gif()).andExpect(status().isOk());

        assertThat(imageRepository.count()).isEqualTo(1);
        mockMvc.perform(get("/api/users/" + userId + "/avatar"))
                .andExpect(header().string("Content-Type", "image/gif"));
    }

    @Test
    void textFile_isRejected() throws Exception {
        upload(userId, "notes.txt", "text/plain", TestImages.text())
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Only PNG, JPG, GIF and WEBP images are allowed"));

        assertThat(imageRepository.count()).isZero();
    }

    @Test
    void textFileRenamedToPng_isRejectedByContent() throws Exception {
        upload(userId, "fake.png", "image/png", TestImages.text())
                .andExpect(status().isBadRequest());

        assertThat(imageRepository.count()).isZero();
    }

    @Test
    void emptyFile_isRejected() throws Exception {
        upload(userId, "empty.png", "image/png", new byte[0])
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Image file is empty"));
    }

    @Test
    void imageOver8Mb_isRejected() throws Exception {
        byte[] big = TestImages.pngOfSize((int) ImageValidator.MAX_SIZE_BYTES + 1);

        upload(userId, "big.png", "image/png", big)
                .andExpect(status().is(413))
                .andExpect(jsonPath("$.error").value("Image must be at most 8 MB"));

        assertThat(imageRepository.count()).isZero();
    }

    @Test
    void missingFilePart_isRejected() throws Exception {
        mockMvc.perform(multipart(HttpMethod.PUT, "/api/users/" + userId + "/avatar"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void uploadForUnknownUser_returns404() throws Exception {
        upload(999999L, "me.png", "image/png", TestImages.png()).andExpect(status().isNotFound());
    }

    @Test
    void getWithoutImage_returns404() throws Exception {
        mockMvc.perform(get("/api/users/" + userId + "/avatar"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("Profile image not found"));
    }

    @Test
    void delete_removesImage() throws Exception {
        upload(userId, "me.png", "image/png", TestImages.png()).andExpect(status().isOk());

        mockMvc.perform(delete("/api/users/" + userId + "/avatar")).andExpect(status().isNoContent());
        mockMvc.perform(get("/api/users/" + userId + "/avatar")).andExpect(status().isNotFound());
    }
}

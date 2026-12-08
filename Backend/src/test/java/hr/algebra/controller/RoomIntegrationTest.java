package hr.algebra.controller;

import hr.algebra.model.Subject;
import hr.algebra.model.User;
import hr.algebra.repository.RoomRepository;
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

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class RoomIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private RoomRepository roomRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private SubjectRepository subjectRepository;

    private Long hostId;
    private Long subjectId;

    @BeforeEach
    void setUp() {
        roomRepository.deleteAll();
        userRepository.deleteAll();
        subjectId = subjectRepository.findByName("Matematika 1")
                .orElseGet(this::saveMathSubject)
                .getId();

        User host = new User();
        host.setEmail("host@example.com");
        host.setUsername("host");
        host.setPasswordHash("hash");
        hostId = userRepository.save(host).getId();
    }

    @AfterEach
    void cleanUp() {
        roomRepository.deleteAll();
    }

    private ResultActions createRoom(Long hostId, Instant startTime, int durationMinutes) throws Exception {
        String body = """
                {"hostId":%d,"startTime":"%s","durationMinutes":%d}
                """.formatted(hostId, startTime, durationMinutes);
        return mockMvc.perform(post("/api/rooms")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }

    private Subject saveMathSubject() {
        Subject subject = new Subject();
        subject.setName("Matematika 1");
        return subjectRepository.save(subject);
    }

    private ResultActions createRoom(Long hostId, Long subjectId, boolean isPrivate) throws Exception {
        String body = """
                {"hostId":%d,"startTime":"%s","durationMinutes":60,"subjectId":%s,"isPrivate":%b}
                """.formatted(hostId, tomorrow(), subjectId, isPrivate);
        return mockMvc.perform(post("/api/rooms")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }

    private Instant tomorrow() {
        return Instant.now().plus(1, ChronoUnit.DAYS).truncatedTo(ChronoUnit.MINUTES);
    }

    @Test
    void create_validRequest_returns201AndSavesScheduledRoom() throws Exception {
        createRoom(hostId, tomorrow(), 60)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.hostId").value(hostId))
                .andExpect(jsonPath("$.durationMinutes").value(60))
                .andExpect(jsonPath("$.status").value("SCHEDULED"));

        assertThat(roomRepository.count()).isEqualTo(1);
    }

    @Test
    void create_startTimeInPast_returns400() throws Exception {
        createRoom(hostId, Instant.now().minus(1, ChronoUnit.HOURS), 60)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.startTime").exists());

        assertThat(roomRepository.count()).isZero();
    }

    @Test
    void create_durationTooShort_returns400() throws Exception {
        createRoom(hostId, tomorrow(), 10)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.durationMinutes").exists());
    }

    @Test
    void create_durationTooLong_returns400() throws Exception {
        createRoom(hostId, tomorrow(), 255)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.durationMinutes").exists());
    }

    @Test
    void create_durationNotMultipleOf15_returns400() throws Exception {
        createRoom(hostId, tomorrow(), 50)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Duration must be a multiple of 15 minutes"));
    }

    @Test
    void create_unknownHost_returns404() throws Exception {
        createRoom(hostId + 999, tomorrow(), 60)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("User not found"));
    }

    // ---------- theme and privacy (G3FR-370) ----------

    @Test
    void create_withThemeAndPrivacy_savesBoth() throws Exception {
        createRoom(hostId, subjectId, true)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.subjectId").value(subjectId))
                .andExpect(jsonPath("$.subjectName").value("Matematika 1"))
                .andExpect(jsonPath("$.isPrivate").value(true));

        assertThat(roomRepository.findAll().get(0).isPrivate()).isTrue();
    }

    @Test
    void create_withoutThemeAndPrivacy_roomIsPublicAndWithoutTheme() throws Exception {
        createRoom(hostId, tomorrow(), 60)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.subjectId").doesNotExist())
                .andExpect(jsonPath("$.isPrivate").value(false));

        assertThat(roomRepository.findAll().get(0).isPrivate()).isFalse();
    }

    @Test
    void create_publicRoomWithTheme_isAllowed() throws Exception {
        createRoom(hostId, subjectId, false)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.subjectName").value("Matematika 1"))
                .andExpect(jsonPath("$.isPrivate").value(false));
    }

    @Test
    void create_unknownTheme_returns400() throws Exception {
        createRoom(hostId, subjectId + 9999, false)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Subject not found"));

        assertThat(roomRepository.count()).isZero();
    }
}

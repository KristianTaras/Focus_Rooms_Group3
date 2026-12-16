package hr.algebra.controller;

import hr.algebra.model.Message;
import hr.algebra.model.Room;
import hr.algebra.model.RoomParticipant;
import hr.algebra.model.User;
import hr.algebra.repository.MessageRepository;
import hr.algebra.repository.RoomParticipantRepository;
import hr.algebra.repository.RoomRepository;
import hr.algebra.repository.SharedNoteRepository;
import hr.algebra.repository.UserRepository;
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

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestPropertySource(properties = "rooms.scheduler.enabled=false")
class NoteExportIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private UserRepository userRepository;
    @Autowired private RoomRepository roomRepository;
    @Autowired private RoomParticipantRepository participantRepository;
    @Autowired private MessageRepository messageRepository;
    @Autowired private SharedNoteRepository sharedNoteRepository;

    private final List<Long> users = new ArrayList<>();

    private User me;
    private User ana;
    private User stranger;
    private Long roomId;

    @BeforeEach
    void setUp() {
        me = user("note_me");
        ana = user("note_ana");
        stranger = user("note_stranger");

        Room room = new Room();
        room.setHost(me);
        room.setStartTime(Instant.parse("2026-12-01T09:00:00Z"));
        room.setDurationMinutes(60);
        room.start();
        room.close();
        roomId = roomRepository.save(room).getId();

        Room saved = roomRepository.findById(roomId).orElseThrow();
        participantRepository.save(new RoomParticipant(saved, me));
        participantRepository.save(new RoomParticipant(saved, ana));

        Message message = new Message();
        message.setRoom(saved);
        message.setSender(me);
        message.setContent("Bok, krecemo?");
        messageRepository.save(message);
    }

    @AfterEach
    void tearDown() {
        sharedNoteRepository.deleteAll();
        messageRepository.deleteAll(messageRepository.findByRoomIdOrderBySentAtAsc(roomId));
        participantRepository.deleteAll(participantRepository.findByRoomId(roomId));
        roomRepository.deleteById(roomId);
        userRepository.deleteAllById(users);
        users.clear();
    }

    private User user(String username) {
        User u = new User();
        u.setEmail(username + "@example.com");
        u.setUsername(username);
        u.setPasswordHash("hash");
        u = userRepository.save(u);
        users.add(u.getId());
        return u;
    }

    private ResultActions download(User user, String format) throws Exception {
        return mockMvc.perform(get("/api/users/" + user.getId() + "/rooms/" + roomId + "/note")
                .param("format", format));
    }

    private ResultActions share(User user, String body) throws Exception {
        return mockMvc.perform(post("/api/users/" + user.getId() + "/rooms/" + roomId + "/note/share")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }

    @Test
    void participantDownloadsTxt() throws Exception {
        String content = download(me, "txt")
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);

        assertThat(content).contains("Focus Rooms");
        assertThat(content).contains("note_me: Bok, krecemo?");
    }

    @Test
    void participantDownloadsPdf() throws Exception {
        byte[] content = download(me, "pdf")
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsByteArray();

        assertThat(new String(content, 0, 4, StandardCharsets.ISO_8859_1)).isEqualTo("%PDF");
    }

    @Test
    void strangerCannotDownload() throws Exception {
        download(stranger, "txt").andExpect(status().isForbidden());
    }

    @Test
    void unknownFormatIsRejected() throws Exception {
        download(me, "docx").andExpect(status().isBadRequest());
    }

    @Test
    void sharesNoteWithParticipant() throws Exception {
        share(me, "{\"recipientIds\":[" + ana.getId() + "],\"format\":\"pdf\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.shared").value(1));

        assertThat(sharedNoteRepository.existsByRoomIdAndSharedWithId(roomId, ana.getId())).isTrue();
    }

    @Test
    void sharingTwiceKeepsOneRow() throws Exception {
        String body = "{\"recipientIds\":[" + ana.getId() + "],\"format\":\"txt\"}";
        share(me, body).andExpect(status().isOk());

        share(me, body).andExpect(status().isOk()).andExpect(jsonPath("$.shared").value(0));

        assertThat(sharedNoteRepository.findBySharedWithIdOrderBySharedAtDesc(ana.getId())).hasSize(1);
    }

    @Test
    void cannotShareWithUserOutsideRoom() throws Exception {
        share(me, "{\"recipientIds\":[" + stranger.getId() + "],\"format\":\"txt\"}")
                .andExpect(status().isBadRequest());

        assertThat(sharedNoteRepository.count()).isZero();
    }

    @Test
    void recipientSeesSharedNote() throws Exception {
        share(me, "{\"recipientIds\":[" + ana.getId() + "],\"format\":\"txt\"}").andExpect(status().isOk());

        mockMvc.perform(get("/api/users/" + ana.getId() + "/shared-notes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].roomId").value(roomId))
                .andExpect(jsonPath("$[0].sharedByUsername").value("note_me"));
    }
}

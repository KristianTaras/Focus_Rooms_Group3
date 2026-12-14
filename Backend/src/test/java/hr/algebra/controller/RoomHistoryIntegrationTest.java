package hr.algebra.controller;

import hr.algebra.model.Message;
import hr.algebra.model.Room;
import hr.algebra.model.RoomParticipant;
import hr.algebra.model.Subject;
import hr.algebra.model.User;
import hr.algebra.repository.MessageRepository;
import hr.algebra.repository.RoomParticipantRepository;
import hr.algebra.repository.RoomRepository;
import hr.algebra.repository.SubjectRepository;
import hr.algebra.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// QA tests (G3FR-376): history of held rooms (pagination, date and topic filters) and the room record,
// which only participants may open
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestPropertySource(properties = "rooms.scheduler.enabled=false")
class RoomHistoryIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private UserRepository userRepository;
    @Autowired private RoomRepository roomRepository;
    @Autowired private RoomParticipantRepository participantRepository;
    @Autowired private MessageRepository messageRepository;
    @Autowired private SubjectRepository subjectRepository;

    private final List<Long> users = new ArrayList<>();
    private final List<Long> rooms = new ArrayList<>();

    private User me;
    private User ana;
    private User stranger;
    private Long r1;   // 1.12. 10:00 (Zagreb), Programiranje, me + ana, 2 messages
    private Long r2;   // 5.12. 18:00, Baze podataka, me
    private Long r3;   // 10.12., me is the host but never joined – only ana took part
    private Long r5;   // 30.11. 23:30 UTC = 1.12. 00:30 in Zagreb, me
    private Long subjectDatabases;

    @BeforeEach
    void setUp() throws InterruptedException {
        Subject programming = subjectRepository.findByName("Programiranje").orElseThrow();
        Subject databases = subjectRepository.findByName("Baze podataka").orElseThrow();
        subjectDatabases = databases.getId();

        me = user("hist_me");
        ana = user("hist_ana");
        stranger = user("hist_stranger");

        r1 = room("2026-12-01T09:00:00Z", programming, true, me, ana);
        message(r1, me, "Bok, krećemo?");
        Thread.sleep(5);
        message(r1, ana, "Može, otvaram zadatke");

        r2 = room("2026-12-05T17:00:00Z", databases, true, me);
        r3 = room("2026-12-10T08:00:00Z", null, true, ana);
        room("2026-12-12T08:00:00Z", programming, false, me);   // still active – not in the history
        r5 = room("2026-11-30T23:30:00Z", null, true, me);
    }

    @AfterEach
    void tearDown() {
        for (Long roomId : rooms) {
            messageRepository.deleteAll(messageRepository.findByRoomIdOrderBySentAtAsc(roomId));
            participantRepository.deleteAll(participantRepository.findByRoomId(roomId));
        }
        roomRepository.deleteAllById(rooms);
        userRepository.deleteAllById(users);
        rooms.clear();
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

    // The host is always "me"; only the given users are participants
    private Long room(String start, Subject subject, boolean closed, User... participants) {
        Room room = new Room();
        room.setHost(me);
        room.setStartTime(Instant.parse(start));
        room.setDurationMinutes(60);
        room.setSubject(subject);
        room.start();
        if (closed) {
            room.close();
        }
        Room saved = roomRepository.save(room);
        rooms.add(saved.getId());
        for (User participant : participants) {
            participantRepository.save(new RoomParticipant(saved, participant));
        }
        return saved.getId();
    }

    private void message(Long roomId, User sender, String content) {
        Message m = new Message();
        m.setRoom(roomRepository.findById(roomId).orElseThrow());
        m.setSender(sender);
        m.setContent(content);
        messageRepository.save(m);
    }

    private ResultActions history(User user, String... params) throws Exception {
        MockHttpServletRequestBuilder request = get("/api/users/" + user.getId() + "/rooms");
        for (int i = 0; i < params.length; i += 2) {
            request = request.param(params[i], params[i + 1]);
        }
        return mockMvc.perform(request);
    }

    private ResultActions record(User user, Long roomId) throws Exception {
        return mockMvc.perform(get("/api/users/" + user.getId() + "/rooms/" + roomId + "/record"));
    }

    private static int id(Long value) {
        return value.intValue();
    }

    // ---------- history list ----------

    @Test
    void listsOnlyClosedRoomsTheUserTookPartInNewestFirst() throws Exception {
        history(me)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.results[*].roomId", contains(id(r2), id(r1), id(r5))))
                .andExpect(jsonPath("$.totalResults").value(3));
    }

    @Test
    void cardShowsTopicHostAndCounts() throws Exception {
        history(me).andExpect(jsonPath("$.results[1].roomId").value(r1))
                .andExpect(jsonPath("$.results[1].subjectName").value("Programiranje"))
                .andExpect(jsonPath("$.results[1].hostUsername").value("hist_me"))
                .andExpect(jsonPath("$.results[1].participantCount").value(2))
                .andExpect(jsonPath("$.results[1].messageCount").value(2));
    }

    @Test
    void paginates() throws Exception {
        history(me, "size", "2")
                .andExpect(jsonPath("$.results[*].roomId", contains(id(r2), id(r1))))
                .andExpect(jsonPath("$.totalPages").value(2));
        history(me, "size", "2", "page", "1")
                .andExpect(jsonPath("$.results[*].roomId", contains(id(r5))));
    }

    @Test
    void filtersByTopic() throws Exception {
        history(me, "subjectId", subjectDatabases.toString())
                .andExpect(jsonPath("$.results[*].roomId", contains(id(r2))));
    }

    @Test
    void filtersByDateUsingCroatianDays() throws Exception {
        history(me, "from", "2026-12-02").andExpect(jsonPath("$.results[*].roomId", contains(id(r2))));
        // 30.11. 23:30 UTC is already 1.12. in Zagreb
        history(me, "from", "2026-12-01", "to", "2026-12-01")
                .andExpect(jsonPath("$.results[*].roomId", contains(id(r1), id(r5))));
        history(me, "to", "2026-11-30").andExpect(jsonPath("$.results", empty()));
    }

    @Test
    void fromAfterToIsRejected() throws Exception {
        history(me, "from", "2026-12-10", "to", "2026-12-01").andExpect(status().isBadRequest());
    }

    @Test
    void unknownUserReturns404() throws Exception {
        mockMvc.perform(get("/api/users/999999/rooms")).andExpect(status().isNotFound());
    }

    // ---------- room record ----------

    @Test
    void participantSeesDetailsParticipantsAndTranscriptInOrder() throws Exception {
        record(ana, r1)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.subjectName").value("Programiranje"))
                .andExpect(jsonPath("$.status").value("CLOSED"))
                .andExpect(jsonPath("$.endsAt").value("2026-12-01T10:00:00Z"))
                .andExpect(jsonPath("$.participants[*].username", contains("hist_ana", "hist_me")))
                .andExpect(jsonPath("$.transcript[*].content", contains("Bok, krećemo?", "Može, otvaram zadatke")))
                .andExpect(jsonPath("$.transcript[0].senderUsername").value("hist_me"));
    }

    @Test
    void nonParticipantCannotOpenTheRecord() throws Exception {
        record(stranger, r1)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("Only participants of this room can see its record"));
        record(ana, r2).andExpect(status().isForbidden());
    }

    @Test
    void hostWhoNeverJoinedIsNotAParticipant() throws Exception {
        record(me, r3).andExpect(status().isForbidden());
        record(ana, r3).andExpect(status().isOk());
    }

    @Test
    void unknownRoomReturns404() throws Exception {
        record(me, 999_999L).andExpect(status().isNotFound());
    }
}

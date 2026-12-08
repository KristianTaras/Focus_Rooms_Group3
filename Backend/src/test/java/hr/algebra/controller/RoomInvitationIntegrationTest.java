package hr.algebra.controller;

import com.jayway.jsonpath.JsonPath;
import hr.algebra.dto.InvitationNotification;
import hr.algebra.model.Friendship;
import hr.algebra.model.InvitationStatus;
import hr.algebra.model.Room;
import hr.algebra.model.RoomInvitation;
import hr.algebra.model.User;
import hr.algebra.repository.FriendshipRepository;
import hr.algebra.repository.RoomInvitationRepository;
import hr.algebra.repository.RoomRepository;
import hr.algebra.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// QA tests (G3FR-371): sending invitations when a room is created, invitation status and notifications
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestPropertySource(properties = "rooms.scheduler.enabled=false")
class RoomInvitationIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private UserRepository userRepository;
    @Autowired private RoomRepository roomRepository;
    @Autowired private RoomInvitationRepository invitationRepository;
    @Autowired private FriendshipRepository friendshipRepository;

    @MockitoBean private SimpMessagingTemplate messaging;

    private final List<Long> users = new ArrayList<>();

    private User host;
    private User ana;
    private User marko;
    private User stranger;

    @BeforeEach
    void setUp() {
        host = saveUser("inv_host");
        ana = saveUser("inv_ana");
        marko = saveUser("inv_marko");
        stranger = saveUser("inv_stranger");
        friends(host, ana, true);
        friends(marko, host, true);
        friends(stranger, host, false);
    }

    @AfterEach
    void tearDown() {
        invitationRepository.deleteAll();
        roomRepository.findAll().stream()
                .filter(room -> users.contains(room.getHost().getId()))
                .forEach(room -> roomRepository.delete(room));
        friendshipRepository.deleteAll();
        userRepository.deleteAllById(users);
        users.clear();
    }

    private User saveUser(String username) {
        User user = new User();
        user.setEmail(username + "@example.com");
        user.setUsername(username);
        user.setPasswordHash("hash");
        User saved = userRepository.save(user);
        users.add(saved.getId());
        return saved;
    }

    private void friends(User requester, User addressee, boolean accepted) {
        Friendship f = new Friendship(requester, addressee, Instant.now());
        if (accepted) {
            f.accept(Instant.now());
        }
        friendshipRepository.save(f);
    }

    private ResultActions createRoom(String inviteeIds) throws Exception {
        String start = Instant.now().plus(1, ChronoUnit.DAYS).truncatedTo(ChronoUnit.MINUTES).toString();
        String invitees = inviteeIds == null ? "" : ",\"inviteeIds\":" + inviteeIds;
        String body = """
                {"hostId":%d,"startTime":"%s","durationMinutes":60%s}
                """.formatted(host.getId(), start, invitees);
        return mockMvc.perform(post("/api/rooms").contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private Long createRoomAndGetId(String inviteeIds) throws Exception {
        String body = createRoom(inviteeIds).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(body, "$.id")).longValue();
    }

    private Long invitationFor(Long roomId, User recipient) {
        return invitationRepository.findByRoomId(roomId).stream()
                .filter(i -> i.getRecipient().getId().equals(recipient.getId()))
                .findFirst().orElseThrow().getId();
    }

    private ResultActions respond(User user, Long invitationId, String action) throws Exception {
        return mockMvc.perform(post("/api/users/" + user.getId() + "/invitations/" + invitationId + "/" + action));
    }

    private ResultActions received(User user) throws Exception {
        return mockMvc.perform(get("/api/users/" + user.getId() + "/invitations"));
    }

    private String ids(User... list) {
        return "[" + String.join(",", java.util.Arrays.stream(list).map(u -> u.getId().toString()).toList()) + "]";
    }

    // ---------- sending ----------

    @Test
    void creatingRoomSendsPendingInvitationToEveryFriend() throws Exception {
        Long roomId = createRoomAndGetId(ids(ana, marko));

        List<RoomInvitation> invitations = invitationRepository.findByRoomId(roomId);
        assertThat(invitations).extracting(i -> i.getRecipient().getUsername())
                .containsExactlyInAnyOrder("inv_ana", "inv_marko");
        assertThat(invitations).allMatch(i -> i.getStatus() == InvitationStatus.PENDING);
    }

    @Test
    void invitedFriendsGetInAppNotification() throws Exception {
        Long roomId = createRoomAndGetId(ids(ana));

        verify(messaging).convertAndSend(eq("/topic/users/" + ana.getId() + "/notifications"),
                argThat((Object payload) -> payload instanceof InvitationNotification n
                        && InvitationNotification.ROOM_INVITATION_RECEIVED.equals(n.type())
                        && n.invitation().roomId().equals(roomId)
                        && n.invitation().hostUsername().equals("inv_host")));
    }

    @Test
    void duplicatesAndTheHostAreIgnored() throws Exception {
        Long roomId = createRoomAndGetId(ids(ana, ana, host));

        assertThat(invitationRepository.findByRoomId(roomId)).hasSize(1);
    }

    @Test
    void roomWithoutInviteesWorksAsBefore() throws Exception {
        Long roomId = createRoomAndGetId(null);

        assertThat(invitationRepository.findByRoomId(roomId)).isEmpty();
        verify(messaging, never()).convertAndSend(any(String.class), any(Object.class));
    }

    @Test
    void onlyFriendsCanBeInvitedAndNothingIsSavedOtherwise() throws Exception {
        long roomsBefore = roomRepository.count();

        createRoom(ids(ana, stranger))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("You can only invite your friends"));

        assertThat(roomRepository.count()).isEqualTo(roomsBefore);
        assertThat(invitationRepository.count()).isZero();
        verify(messaging, never()).convertAndSend(any(String.class), any(Object.class));
    }

    @Test
    void unknownInviteeIsRejected() throws Exception {
        createRoom("[999999]")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Invited user not found"));
    }

    // ---------- list and status ----------

    @Test
    void recipientSeesPendingInvitationWithRoomDetails() throws Exception {
        Long roomId = createRoomAndGetId(ids(ana));

        received(ana)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].roomId").value(roomId))
                .andExpect(jsonPath("$[0].hostUsername").value("inv_host"))
                .andExpect(jsonPath("$[0].status").value("PENDING"))
                .andExpect(jsonPath("$[0].durationMinutes").value(60))
                .andExpect(jsonPath("$[0].roomStatus").value("SCHEDULED"));

        received(marko).andExpect(jsonPath("$", empty()));
    }

    @Test
    void acceptedInvitationStaysInTheListAsAccepted() throws Exception {
        Long roomId = createRoomAndGetId(ids(ana));

        respond(ana, invitationFor(roomId, ana), "accept")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACCEPTED"));

        received(ana).andExpect(jsonPath("$[*].status", contains("ACCEPTED")));
    }

    @Test
    void rejectedInvitationDisappearsFromTheList() throws Exception {
        Long roomId = createRoomAndGetId(ids(ana));

        respond(ana, invitationFor(roomId, ana), "reject")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REJECTED"));

        received(ana).andExpect(jsonPath("$", empty()));
    }

    @Test
    void answeredInvitationCannotBeAnsweredAgain() throws Exception {
        Long roomId = createRoomAndGetId(ids(ana));
        Long invitationId = invitationFor(roomId, ana);
        respond(ana, invitationId, "accept");

        respond(ana, invitationId, "reject")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("Invitation is no longer pending"));
    }

    @Test
    void onlyTheInvitedUserCanRespond() throws Exception {
        Long roomId = createRoomAndGetId(ids(ana));

        respond(marko, invitationFor(roomId, ana), "accept").andExpect(status().isForbidden());
    }

    @Test
    void unknownInvitationReturns404() throws Exception {
        respond(ana, 999_999L, "accept").andExpect(status().isNotFound());
    }

    @Test
    void invitationsForClosedRoomsAreHiddenAndCannotBeAnswered() throws Exception {
        Long roomId = createRoomAndGetId(ids(ana));
        Room room = roomRepository.findById(roomId).orElseThrow();
        room.start();
        room.close();
        roomRepository.save(room);

        received(ana).andExpect(jsonPath("$", empty()));
        respond(ana, invitationFor(roomId, ana), "accept")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("Room is already closed"));
    }

    @Test
    void unknownUserCannotListInvitations() throws Exception {
        mockMvc.perform(get("/api/users/999999/invitations")).andExpect(status().isNotFound());
    }
}

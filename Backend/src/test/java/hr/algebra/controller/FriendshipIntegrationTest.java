package hr.algebra.controller;

import com.jayway.jsonpath.JsonPath;
import hr.algebra.dto.FriendNotification;
import hr.algebra.model.User;
import hr.algebra.repository.FriendshipRepository;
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

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// QA tests (G3FR-364): sending, accepting, rejecting and all status transitions through the API
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestPropertySource(properties = "rooms.scheduler.enabled=false")
class FriendshipIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private UserRepository userRepository;
    @Autowired private FriendshipRepository friendshipRepository;

    @MockitoBean private SimpMessagingTemplate messaging;

    private Long emma;
    private Long james;
    private Long olivia;

    @BeforeEach
    void setUp() {
        friendshipRepository.deleteAll();
        emma = saveUser("emma.friend@example.com", "emma_w");
        james = saveUser("james.friend@example.com", "james_c");
        olivia = saveUser("olivia.friend@example.com", "olivia_b");
    }

    @AfterEach
    void tearDown() {
        friendshipRepository.deleteAll();
        userRepository.deleteAllById(java.util.List.of(emma, james, olivia));
    }

    private Long saveUser(String email, String username) {
        User user = new User();
        user.setEmail(email);
        user.setUsername(username);
        user.setPasswordHash("hash");
        return userRepository.save(user).getId();
    }

    private ResultActions send(Long from, Long to) throws Exception {
        return mockMvc.perform(post("/api/users/" + from + "/friend-requests")
                .contentType(MediaType.APPLICATION_JSON).content("{\"addresseeId\":" + to + "}"));
    }

    private Long sendAndGetId(Long from, Long to) throws Exception {
        String body = send(from, to).andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(body, "$.id")).longValue();
    }

    private ResultActions respond(Long userId, Long requestId, String action) throws Exception {
        return mockMvc.perform(post("/api/users/" + userId + "/friend-requests/" + requestId + "/" + action));
    }

    private ResultActions relation(Long userId, Long other) throws Exception {
        return mockMvc.perform(get("/api/users/" + userId + "/friends/" + other + "/relation"));
    }

    // ---------- sending ----------

    @Test
    void send_createsPendingRequestVisibleToBothSides() throws Exception {
        send(emma, james)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.requesterUsername").value("emma_w"));

        mockMvc.perform(get("/api/users/" + james + "/friend-requests/received"))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].requesterId").value(emma));
        mockMvc.perform(get("/api/users/" + emma + "/friend-requests/sent"))
                .andExpect(jsonPath("$", hasSize(1)));
        relation(emma, james).andExpect(jsonPath("$.relation").value("REQUEST_SENT"));
        relation(james, emma).andExpect(jsonPath("$.relation").value("REQUEST_RECEIVED"));
    }

    @Test
    void send_notifiesTheRecipient() throws Exception {
        send(emma, james).andExpect(status().isCreated());

        verify(messaging).convertAndSend(eq("/topic/users/" + james + "/notifications"),
                argThat((Object n) -> n instanceof FriendNotification fn
                        && fn.type().equals(FriendNotification.FRIEND_REQUEST_RECEIVED)));
    }

    @Test
    void sendToYourself_isRejected() throws Exception {
        send(emma, emma)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("You cannot send a friend request to yourself"));
        assertThat(friendshipRepository.count()).isZero();
    }

    @Test
    void duplicateRequest_isRejected() throws Exception {
        send(emma, james).andExpect(status().isCreated());

        send(emma, james)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("Friend request already sent"));
        assertThat(friendshipRepository.count()).isEqualTo(1);
    }

    @Test
    void requestInOppositeDirection_whilePending_isRejected() throws Exception {
        send(emma, james).andExpect(status().isCreated());

        send(james, emma)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("This user has already sent you a friend request"));
    }

    @Test
    void sendToUnknownUser_returns404() throws Exception {
        send(emma, 999999L).andExpect(status().isNotFound());
    }

    @Test
    void sendWithoutAddressee_returns400() throws Exception {
        mockMvc.perform(post("/api/users/" + emma + "/friend-requests")
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.addresseeId").exists());
    }

    // ---------- PENDING -> ACCEPTED ----------

    @Test
    void accept_makesUsersFriendsOnBothSides() throws Exception {
        Long id = sendAndGetId(emma, james);

        respond(james, id, "accept")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACCEPTED"));

        mockMvc.perform(get("/api/users/" + emma + "/friends"))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].username").value("james_c"));
        mockMvc.perform(get("/api/users/" + james + "/friends"))
                .andExpect(jsonPath("$[0].username").value("emma_w"));
        mockMvc.perform(get("/api/users/" + james + "/friend-requests/received"))
                .andExpect(jsonPath("$", hasSize(0)));
        relation(emma, james).andExpect(jsonPath("$.relation").value("FRIENDS"));
    }

    @Test
    void accept_notifiesTheRequester() throws Exception {
        Long id = sendAndGetId(emma, james);

        respond(james, id, "accept").andExpect(status().isOk());

        verify(messaging).convertAndSend(eq("/topic/users/" + emma + "/notifications"),
                argThat((Object n) -> n instanceof FriendNotification fn
                        && fn.type().equals(FriendNotification.FRIEND_REQUEST_ACCEPTED)));
    }

    @Test
    void friends_cannotSendAnotherRequest() throws Exception {
        Long id = sendAndGetId(emma, james);
        respond(james, id, "accept").andExpect(status().isOk());

        send(emma, james).andExpect(status().isConflict()).andExpect(jsonPath("$.error").value("You are already friends"));
        send(james, emma).andExpect(status().isConflict());
    }

    // ---------- PENDING -> REJECTED ----------

    @Test
    void reject_doesNotCreateFriendship() throws Exception {
        Long id = sendAndGetId(emma, james);

        respond(james, id, "reject")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REJECTED"));

        mockMvc.perform(get("/api/users/" + emma + "/friends")).andExpect(jsonPath("$", hasSize(0)));
        relation(emma, james).andExpect(jsonPath("$.relation").value("NONE"));
    }

    // ---------- REJECTED -> PENDING ----------

    @Test
    void rejectedRequest_canBeSentAgain_reusingTheSameRow() throws Exception {
        Long id = sendAndGetId(emma, james);
        respond(james, id, "reject").andExpect(status().isOk());

        send(emma, james)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.status").value("PENDING"));
        assertThat(friendshipRepository.count()).isEqualTo(1);
    }

    @Test
    void rejectedUser_canSendRequestInOppositeDirection() throws Exception {
        Long id = sendAndGetId(emma, james);
        respond(james, id, "reject").andExpect(status().isOk());

        send(james, emma).andExpect(status().isCreated());
    }

    // ---------- forbidden transitions ----------

    @Test
    void acceptedRequest_cannotBeRejectedOrAcceptedAgain() throws Exception {
        Long id = sendAndGetId(emma, james);
        respond(james, id, "accept").andExpect(status().isOk());

        respond(james, id, "reject")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("Friend request is no longer pending"));
        respond(james, id, "accept").andExpect(status().isConflict());
    }

    @Test
    void rejectedRequest_cannotBeAccepted() throws Exception {
        Long id = sendAndGetId(emma, james);
        respond(james, id, "reject").andExpect(status().isOk());

        respond(james, id, "accept").andExpect(status().isConflict());
    }

    @Test
    void onlyTheRecipientCanRespond() throws Exception {
        Long id = sendAndGetId(emma, james);

        respond(emma, id, "accept").andExpect(status().isForbidden());
        respond(olivia, id, "reject")
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("Only the recipient can respond to this friend request"));
    }

    @Test
    void respondingToUnknownRequest_returns404() throws Exception {
        respond(james, 999999L, "accept")
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("Friend request not found"));
    }

    @Test
    void friendListOfOneUser_doesNotIncludeOthersFriendships() throws Exception {
        respond(james, sendAndGetId(emma, james), "accept").andExpect(status().isOk());
        respond(olivia, sendAndGetId(james, olivia), "accept").andExpect(status().isOk());

        mockMvc.perform(get("/api/users/" + emma + "/friends")).andExpect(jsonPath("$", hasSize(1)));
        mockMvc.perform(get("/api/users/" + james + "/friends")).andExpect(jsonPath("$", hasSize(2)));
    }
}

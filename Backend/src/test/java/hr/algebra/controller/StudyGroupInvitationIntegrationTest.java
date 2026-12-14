package hr.algebra.controller;

import com.jayway.jsonpath.JsonPath;
import hr.algebra.dto.StudyGroupNotification;
import hr.algebra.model.Friendship;
import hr.algebra.model.ProfileVisibility;
import hr.algebra.model.User;
import hr.algebra.model.UserSettings;
import hr.algebra.repository.FriendshipRepository;
import hr.algebra.repository.StudyGroupInvitationRepository;
import hr.algebra.repository.UserRepository;
import hr.algebra.repository.UserSettingsRepository;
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
import java.util.ArrayList;
import java.util.List;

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

// QA tests (G3FR-369): sending and receiving a study group invitation, accept/reject and notifications
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestPropertySource(properties = "rooms.scheduler.enabled=false")
class StudyGroupInvitationIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private UserRepository userRepository;
    @Autowired private UserSettingsRepository settingsRepository;
    @Autowired private FriendshipRepository friendshipRepository;
    @Autowired private StudyGroupInvitationRepository invitationRepository;

    @MockitoBean private SimpMessagingTemplate messaging;

    private final List<Long> created = new ArrayList<>();
    private User grga;
    private User ana;
    private User marko;

    @BeforeEach
    void setUp() {
        grga = user("sg_grga");
        ana = user("sg_ana");
        marko = user("sg_marko");
    }

    @AfterEach
    void tearDown() {
        invitationRepository.deleteAll();
        friendshipRepository.deleteAll();
        settingsRepository.deleteAllById(created);
        userRepository.deleteAllById(created);
        created.clear();
    }

    private User user(String username) {
        User u = new User();
        u.setEmail(username + "@example.com");
        u.setUsername(username);
        u.setPasswordHash("hash");
        u = userRepository.save(u);
        created.add(u.getId());
        return u;
    }

    private void setPrivate(User user) {
        UserSettings settings = new UserSettings();
        settings.setUser(user);
        settings.setVisibility(ProfileVisibility.PRIVATE);
        settingsRepository.save(settings);
    }

    private ResultActions send(User from, User to, String message) throws Exception {
        String body = message == null
                ? "{\"recipientId\":" + to.getId() + "}"
                : "{\"recipientId\":" + to.getId() + ",\"message\":\"" + message + "\"}";
        return mockMvc.perform(post("/api/users/" + from.getId() + "/study-invitations")
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private Long sendAndGetId(User from, User to) throws Exception {
        String body = send(from, to, null).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(body, "$.id")).longValue();
    }

    private ResultActions respond(User user, Long invitationId, String action) throws Exception {
        return mockMvc.perform(post("/api/users/" + user.getId() + "/study-invitations/" + invitationId + "/" + action));
    }

    // ---------- sending and receiving ----------

    @Test
    void sendingCreatesPendingInvitationWithMessage() throws Exception {
        send(grga, ana, "Učimo zajedno Baze?")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.senderUsername").value("sg_grga"))
                .andExpect(jsonPath("$.recipientUsername").value("sg_ana"))
                .andExpect(jsonPath("$.message").value("Učimo zajedno Baze?"))
                .andExpect(jsonPath("$.status").value("PENDING"));
    }

    @Test
    void recipientGetsInAppNotification() throws Exception {
        sendAndGetId(grga, ana);

        verify(messaging).convertAndSend(eq("/topic/users/" + ana.getId() + "/notifications"),
                argThat((Object payload) -> payload instanceof StudyGroupNotification n
                        && StudyGroupNotification.RECEIVED.equals(n.type())
                        && n.invitation().senderUsername().equals("sg_grga")));
    }

    @Test
    void recipientSeesTheInvitationInTheList() throws Exception {
        sendAndGetId(grga, ana);

        mockMvc.perform(get("/api/users/" + ana.getId() + "/study-invitations"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].senderUsername").value("sg_grga"));
        mockMvc.perform(get("/api/users/" + grga.getId() + "/study-invitations"))
                .andExpect(jsonPath("$", empty()));
    }

    // ---------- accept / reject ----------

    @Test
    void acceptingNotifiesTheSenderAndRemovesItFromTheList() throws Exception {
        Long id = sendAndGetId(grga, ana);

        respond(ana, id, "accept")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACCEPTED"));

        verify(messaging).convertAndSend(eq("/topic/users/" + grga.getId() + "/notifications"),
                argThat((Object payload) -> payload instanceof StudyGroupNotification n
                        && StudyGroupNotification.ACCEPTED.equals(n.type())
                        && n.invitation().recipientUsername().equals("sg_ana")));
        mockMvc.perform(get("/api/users/" + ana.getId() + "/study-invitations")).andExpect(jsonPath("$", empty()));
    }

    @Test
    void rejectingDoesNotNotifyTheSender() throws Exception {
        Long id = sendAndGetId(grga, ana);

        respond(ana, id, "reject")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REJECTED"));

        verify(messaging, never()).convertAndSend(eq("/topic/users/" + grga.getId() + "/notifications"), any(Object.class));
    }

    @Test
    void afterRejectionANewInvitationCanBeSent() throws Exception {
        respond(ana, sendAndGetId(grga, ana), "reject");

        send(grga, ana, null).andExpect(status().isCreated());
    }

    @Test
    void answeredInvitationCannotBeAnsweredAgain() throws Exception {
        Long id = sendAndGetId(grga, ana);
        respond(ana, id, "accept");

        respond(ana, id, "reject")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("Invitation is no longer pending"));
    }

    @Test
    void onlyTheRecipientCanRespond() throws Exception {
        Long id = sendAndGetId(grga, ana);

        respond(marko, id, "accept").andExpect(status().isForbidden());
        respond(grga, id, "accept").andExpect(status().isForbidden());
    }

    @Test
    void unknownInvitationReturns404() throws Exception {
        respond(ana, 999_999L, "accept").andExpect(status().isNotFound());
    }

    // ---------- rules ----------

    @Test
    void secondPendingInvitationIsRejectedInBothDirections() throws Exception {
        sendAndGetId(grga, ana);

        send(grga, ana, null).andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("Invitation already sent"));
        send(ana, grga, null).andExpect(status().isConflict());
    }

    @Test
    void cannotInviteYourself() throws Exception {
        send(grga, grga, null).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("You cannot invite yourself"));
    }

    @Test
    void tooLongMessageIsRejected() throws Exception {
        send(grga, ana, "x".repeat(201)).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Message is too long"));
    }

    @Test
    void privateProfileCannotBeInvitedByStrangers() throws Exception {
        setPrivate(ana);

        send(grga, ana, null).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("This user's profile is private"));
    }

    @Test
    void privateProfileCanBeInvitedByAFriend() throws Exception {
        setPrivate(ana);
        Friendship f = new Friendship(grga, ana, Instant.now());
        f.accept(Instant.now());
        friendshipRepository.save(f);

        send(grga, ana, null).andExpect(status().isCreated());
    }

    @Test
    void deactivatedUserCannotBeInvited() throws Exception {
        ana.deactivate();
        userRepository.save(ana);

        send(grga, ana, null).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("This user is not available"));
    }

    @Test
    void unknownRecipientAndSender() throws Exception {
        mockMvc.perform(post("/api/users/" + grga.getId() + "/study-invitations")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"recipientId\":999999}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Invited user not found"));
        mockMvc.perform(post("/api/users/999999/study-invitations")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"recipientId\":" + ana.getId() + "}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void missingRecipientReturns400() throws Exception {
        mockMvc.perform(post("/api/users/" + grga.getId() + "/study-invitations")
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
    }
}

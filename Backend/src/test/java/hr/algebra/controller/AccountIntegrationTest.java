package hr.algebra.controller;

import hr.algebra.image.TestImages;
import hr.algebra.model.AccountStatus;
import hr.algebra.model.Friendship;
import hr.algebra.model.Message;
import hr.algebra.model.Profile;
import hr.algebra.model.ProfileImage;
import hr.algebra.model.ProfileVisibility;
import hr.algebra.model.Rating;
import hr.algebra.model.Room;
import hr.algebra.model.RoomInvitation;
import hr.algebra.model.User;
import hr.algebra.model.UserSettings;
import hr.algebra.repository.FriendshipRepository;
import hr.algebra.repository.MessageRepository;
import hr.algebra.repository.ProfileImageRepository;
import hr.algebra.repository.ProfileRepository;
import hr.algebra.repository.RatingRepository;
import hr.algebra.repository.RoomInvitationRepository;
import hr.algebra.repository.RoomParticipantRepository;
import hr.algebra.repository.RoomRepository;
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
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// QA tests (G3FR-363): deactivation, reactivation, deletion and consistency of friends and rooms after deletion
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestPropertySource(properties = "rooms.scheduler.enabled=false")
class AccountIntegrationTest {

    private static final String PASSWORD = "Sunflower#482";

    @Autowired private MockMvc mockMvc;
    @Autowired private PasswordEncoder encoder;
    @Autowired private TransactionTemplate tx;
    @Autowired private UserRepository users;
    @Autowired private FriendshipRepository friendships;
    @Autowired private ProfileRepository profiles;
    @Autowired private ProfileImageRepository images;
    @Autowired private UserSettingsRepository settings;
    @Autowired private RoomRepository rooms;
    @Autowired private RatingRepository ratings;
    @Autowired private MessageRepository messages;
    @Autowired private RoomInvitationRepository invitations;
    @Autowired private RoomParticipantRepository participants;

    @MockitoBean private SimpMessagingTemplate messaging;

    private User emma;
    private User james;

    @BeforeEach
    void setUp() {
        cleanUp();
        emma = saveUser("emma.account@example.com", "emma_w");
        james = saveUser("james.account@example.com", "james_c");
    }

    @AfterEach
    void cleanUp() {
        messages.deleteAll();
        ratings.deleteAll();
        invitations.deleteAll();
        participants.deleteAll();
        rooms.deleteAll();
        friendships.deleteAll();
        images.deleteAll();
        settings.deleteAll();
        profiles.deleteAll();
        users.deleteAll();
    }

    private User saveUser(String email, String username) {
        User user = new User();
        user.setEmail(email);
        user.setUsername(username);
        user.setPasswordHash(encoder.encode(PASSWORD));
        return users.save(user);
    }

    private String passwordBody(String password) {
        return "{\"password\":\"" + password + "\"}";
    }

    private ResultActions deactivate(Long id, String password) throws Exception {
        return mockMvc.perform(post("/api/users/" + id + "/account/deactivate")
                .contentType(MediaType.APPLICATION_JSON).content(passwordBody(password)));
    }

    private ResultActions delete(Long id, String password) throws Exception {
        return mockMvc.perform(post("/api/users/" + id + "/account/delete")
                .contentType(MediaType.APPLICATION_JSON).content(passwordBody(password)));
    }

    private ResultActions login(String email, String password) throws Exception {
        return mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}"));
    }

    private ResultActions reactivate(String email, String password) throws Exception {
        return mockMvc.perform(post("/api/auth/reactivate").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}"));
    }

    private void makeFriends(User a, User b) {
        Friendship f = new Friendship(a, b, Instant.now());
        f.accept(Instant.now());
        friendships.save(f);
    }

    private Room saveRoom(User host) {
        Room room = new Room();
        room.setHost(host);
        room.setStartTime(Instant.parse("2026-12-20T10:00:00Z"));
        room.setDurationMinutes(60);
        return rooms.save(room);
    }

    // ---------- status, deactivation, reactivation ----------

    @Test
    void newAccount_isActive() throws Exception {
        mockMvc.perform(get("/api/users/" + emma.getId() + "/account"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACTIVE"));
    }

    @Test
    void deactivate_withWrongPassword_changesNothing() throws Exception {
        deactivate(emma.getId(), "Wrong!Pass1")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Password is incorrect"));

        assertThat(users.findById(emma.getId()).orElseThrow().getStatus()).isEqualTo(AccountStatus.ACTIVE);
    }

    @Test
    void deactivate_withoutPassword_returns400() throws Exception {
        deactivate(emma.getId(), "").andExpect(status().isBadRequest()).andExpect(jsonPath("$.password").exists());
    }

    @Test
    void deactivatedAccount_cannotLogIn_untilReactivated() throws Exception {
        deactivate(emma.getId(), PASSWORD)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DEACTIVATED"));

        login("emma.account@example.com", PASSWORD)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("Account is deactivated"));

        reactivate("emma.account@example.com", PASSWORD)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("emma_w"));
        login("emma.account@example.com", PASSWORD).andExpect(status().isOk());
    }

    @Test
    void reactivate_withWrongPassword_returns401() throws Exception {
        deactivate(emma.getId(), PASSWORD).andExpect(status().isOk());

        reactivate("emma.account@example.com", "Wrong!Pass1").andExpect(status().isUnauthorized());
    }

    @Test
    void reactivate_activeAccount_returns409() throws Exception {
        reactivate("emma.account@example.com", PASSWORD).andExpect(status().isConflict());
    }

    @Test
    void deactivatedAccount_keepsFriendshipsButIsHiddenFromFriendListAndSearch() throws Exception {
        makeFriends(emma, james);
        mockMvc.perform(get("/api/users/" + james.getId() + "/search").param("q", "emma"))
                .andExpect(jsonPath("$.results", hasSize(1)));

        deactivate(emma.getId(), PASSWORD).andExpect(status().isOk());

        mockMvc.perform(get("/api/users/" + james.getId() + "/friends")).andExpect(jsonPath("$", hasSize(0)));
        mockMvc.perform(get("/api/users/" + james.getId() + "/search").param("q", "emma"))
                .andExpect(jsonPath("$.results", hasSize(0)));
        assertThat(friendships.count()).isEqualTo(1);

        reactivate("emma.account@example.com", PASSWORD).andExpect(status().isOk());
        mockMvc.perform(get("/api/users/" + james.getId() + "/friends")).andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    void friendRequestToDeactivatedAccount_returns404() throws Exception {
        deactivate(emma.getId(), PASSWORD).andExpect(status().isOk());

        mockMvc.perform(post("/api/users/" + james.getId() + "/friend-requests")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"addresseeId\":" + emma.getId() + "}"))
                .andExpect(status().isNotFound());
    }

    // ---------- deletion ----------

    @Test
    void delete_withWrongPassword_changesNothing() throws Exception {
        delete(emma.getId(), "Wrong!Pass1").andExpect(status().isBadRequest());

        assertThat(users.findById(emma.getId()).orElseThrow().getStatus()).isEqualTo(AccountStatus.ACTIVE);
    }

    @Test
    void deletedAccount_isAnonymizedAndCannotLogIn() throws Exception {
        delete(emma.getId(), PASSWORD).andExpect(status().isNoContent());

        User deleted = users.findById(emma.getId()).orElseThrow();
        assertThat(deleted.getStatus()).isEqualTo(AccountStatus.DELETED);
        assertThat(deleted.getEmail()).doesNotContain("emma");
        assertThat(deleted.getUsername()).isEqualTo("deleted_user_" + emma.getId());

        login("emma.account@example.com", PASSWORD).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/users/" + emma.getId() + "/account")).andExpect(status().isNotFound());
        delete(emma.getId(), PASSWORD).andExpect(status().isNotFound());
    }

    @Test
    void emailOfDeletedAccount_canBeUsedForNewRegistration() throws Exception {
        delete(emma.getId(), PASSWORD).andExpect(status().isNoContent());

        mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"emma_new\",\"email\":\"emma.account@example.com\",\"password\":\"" + PASSWORD + "\"}"))
                .andExpect(status().isCreated());
    }

    @Test
    void deletion_removesFriendshipsOnBothSides() throws Exception {
        User olivia = saveUser("olivia.account@example.com", "olivia_b");
        makeFriends(emma, james);
        makeFriends(olivia, emma);
        friendships.save(new Friendship(james, olivia, Instant.now()));

        delete(emma.getId(), PASSWORD).andExpect(status().isNoContent());

        mockMvc.perform(get("/api/users/" + james.getId() + "/friends")).andExpect(jsonPath("$", hasSize(0)));
        mockMvc.perform(get("/api/users/" + olivia.getId() + "/friends")).andExpect(jsonPath("$", hasSize(0)));
        // friendship between the other two users is untouched
        assertThat(friendships.count()).isEqualTo(1);
        mockMvc.perform(get("/api/users/" + olivia.getId() + "/friend-requests/received"))
                .andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    void deletion_removesProfileImageAndSettings() throws Exception {
        tx.executeWithoutResult(s -> {
            User user = users.findById(emma.getId()).orElseThrow();
            Profile profile = new Profile();
            profile.setUser(user);
            profile.setFirstName("Emma");
            profile.setLastName("Wilson");
            profile.setStudyProgram("Software Engineering");
            profile.setStudyYear(2);
            profiles.save(profile);
            ProfileImage image = new ProfileImage();
            image.setUser(user);
            image.setContentType("image/png");
            image.setData(TestImages.png());
            image.setUpdatedAt(Instant.now());
            images.save(image);
            UserSettings userSettings = new UserSettings();
            userSettings.setUser(user);
            userSettings.setVisibility(ProfileVisibility.PRIVATE);
            settings.save(userSettings);
        });

        delete(emma.getId(), PASSWORD).andExpect(status().isNoContent());

        assertThat(profiles.findById(emma.getId())).isEmpty();
        assertThat(images.findById(emma.getId())).isEmpty();
        assertThat(settings.findById(emma.getId())).isEmpty();
    }

    @Test
    void roomsRatingsAndMessages_stayButPointToAnonymizedUser() throws Exception {
        Room hosted = saveRoom(emma);
        Room joined = saveRoom(james);
        Rating rating = new Rating();
        rating.setRoom(joined);
        rating.setUser(emma);
        rating.setScore(4);
        rating.setComment("Great session, thanks James!");
        ratings.save(rating);
        Message message = new Message();
        message.setRoom(joined);
        message.setSender(emma);
        message.setContent("Hi everyone");
        messages.save(message);

        delete(emma.getId(), PASSWORD).andExpect(status().isNoContent());

        tx.executeWithoutResult(s -> {
            assertThat(rooms.findById(hosted.getId()).orElseThrow().getHost().getUsername())
                    .isEqualTo("deleted_user_" + emma.getId());
            Rating kept = ratings.findById(rating.getId()).orElseThrow();
            assertThat(kept.getScore()).isEqualTo(4);
            assertThat(kept.getComment()).isNull();
            Message keptMessage = messages.findById(message.getId()).orElseThrow();
            assertThat(keptMessage.getContent()).isEqualTo("Hi everyone");
            assertThat(keptMessage.getSender().getStatus()).isEqualTo(AccountStatus.DELETED);
        });
        assertThat(rooms.count()).isEqualTo(2);
    }

    @Test
    void deletion_removesOnlyPendingInvitations() throws Exception {
        Room first = saveRoom(james);
        Room second = saveRoom(james);
        invitations.save(new RoomInvitation(first, emma, Instant.now()));
        RoomInvitation answered = new RoomInvitation(second, emma, Instant.now());
        answered.accept(Instant.now());
        invitations.save(answered);

        delete(emma.getId(), PASSWORD).andExpect(status().isNoContent());

        assertThat(invitations.findAll()).hasSize(1)
                .first().satisfies(i -> assertThat(i.getId()).isEqualTo(answered.getId()));
    }

    @Test
    void deletedAccount_disappearsFromSearch() throws Exception {
        delete(emma.getId(), PASSWORD).andExpect(status().isNoContent());

        mockMvc.perform(get("/api/users/" + james.getId() + "/search").param("q", "deleted"))
                .andExpect(jsonPath("$.results", hasSize(0)));
    }
}

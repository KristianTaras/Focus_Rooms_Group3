package hr.algebra.controller;

import hr.algebra.dto.FriendNotification;
import hr.algebra.model.Friendship;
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

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// QA tests (G3FR-366): removing a friend removes the connection for both users
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestPropertySource(properties = "rooms.scheduler.enabled=false")
class FriendRemovalIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private UserRepository users;
    @Autowired private FriendshipRepository friendships;

    @MockitoBean private SimpMessagingTemplate messaging;

    private User emma;
    private User james;
    private User olivia;

    @BeforeEach
    void setUp() {
        friendships.deleteAll();
        emma = saveUser("emma.remove@example.com", "emma_w");
        james = saveUser("james.remove@example.com", "james_c");
        olivia = saveUser("olivia.remove@example.com", "olivia_b");
    }

    @AfterEach
    void tearDown() {
        friendships.deleteAll();
        users.deleteAllById(List.of(emma.getId(), james.getId(), olivia.getId()));
    }

    private User saveUser(String email, String username) {
        User user = new User();
        user.setEmail(email);
        user.setUsername(username);
        user.setPasswordHash("hash");
        return users.save(user);
    }

    private void makeFriends(User requester, User addressee) {
        Friendship f = new Friendship(requester, addressee, Instant.now());
        f.accept(Instant.now());
        friendships.save(f);
    }

    private ResultActions remove(Long userId, Long friendId) throws Exception {
        return mockMvc.perform(delete("/api/users/" + userId + "/friends/" + friendId));
    }

    private ResultActions friendsOf(User user) throws Exception {
        return mockMvc.perform(get("/api/users/" + user.getId() + "/friends"));
    }

    private ResultActions relation(User user, User other) throws Exception {
        return mockMvc.perform(get("/api/users/" + user.getId() + "/friends/" + other.getId() + "/relation"));
    }

    @Test
    void remove_deletesConnectionForBothUsers() throws Exception {
        makeFriends(emma, james);

        remove(emma.getId(), james.getId()).andExpect(status().isNoContent());

        friendsOf(emma).andExpect(jsonPath("$", hasSize(0)));
        friendsOf(james).andExpect(jsonPath("$", hasSize(0)));
        relation(emma, james).andExpect(jsonPath("$.relation").value("NONE"));
        relation(james, emma).andExpect(jsonPath("$.relation").value("NONE"));
        assertThat(friendships.count()).isZero();
    }

    @Test
    void addresseeCanAlsoRemove_theFriendshipWorksInBothDirections() throws Exception {
        makeFriends(emma, james);

        remove(james.getId(), emma.getId()).andExpect(status().isNoContent());

        friendsOf(emma).andExpect(jsonPath("$", hasSize(0)));
        friendsOf(james).andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void remove_keepsOtherFriendships() throws Exception {
        makeFriends(emma, james);
        makeFriends(emma, olivia);
        makeFriends(james, olivia);

        remove(emma.getId(), james.getId()).andExpect(status().isNoContent());

        friendsOf(emma).andExpect(jsonPath("$", hasSize(1))).andExpect(jsonPath("$[0].username").value("olivia_b"));
        friendsOf(james).andExpect(jsonPath("$", hasSize(1))).andExpect(jsonPath("$[0].username").value("olivia_b"));
        friendsOf(olivia).andExpect(jsonPath("$", hasSize(2)));
    }

    @Test
    void remove_notifiesTheOtherUser() throws Exception {
        makeFriends(emma, james);

        remove(emma.getId(), james.getId()).andExpect(status().isNoContent());

        verify(messaging).convertAndSend(eq("/topic/users/" + james.getId() + "/notifications"),
                argThat((Object n) -> n instanceof FriendNotification fn
                        && fn.type().equals(FriendNotification.FRIEND_REMOVED)));
    }

    @Test
    void afterRemoval_aNewFriendRequestCanBeSent() throws Exception {
        makeFriends(emma, james);
        remove(emma.getId(), james.getId()).andExpect(status().isNoContent());

        mockMvc.perform(post("/api/users/" + james.getId() + "/friend-requests")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"addresseeId\":" + emma.getId() + "}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"));
    }

    @Test
    void removingTwice_returns404() throws Exception {
        makeFriends(emma, james);
        remove(emma.getId(), james.getId()).andExpect(status().isNoContent());

        remove(emma.getId(), james.getId())
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("You are not friends"));
    }

    @Test
    void pendingRequest_isNotAFriendship() throws Exception {
        friendships.save(new Friendship(emma, james, Instant.now()));

        remove(emma.getId(), james.getId()).andExpect(status().isNotFound());
        assertThat(friendships.count()).isEqualTo(1);
    }

    @Test
    void removingYourself_returns400() throws Exception {
        remove(emma.getId(), emma.getId())
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("You cannot remove yourself"));
    }

    @Test
    void unknownUser_returns404() throws Exception {
        remove(emma.getId(), 999999L).andExpect(status().isNotFound());
    }
}

package hr.algebra.controller;

import com.jayway.jsonpath.JsonPath;
import hr.algebra.model.Friendship;
import hr.algebra.model.Profile;
import hr.algebra.model.ProfileVisibility;
import hr.algebra.model.StudyGroupInvitation;
import hr.algebra.model.Subject;
import hr.algebra.model.User;
import hr.algebra.model.UserSettings;
import hr.algebra.repository.FriendshipRepository;
import hr.algebra.repository.ProfileRepository;
import hr.algebra.repository.StudyGroupInvitationRepository;
import hr.algebra.repository.SubjectRepository;
import hr.algebra.repository.UserRepository;
import hr.algebra.repository.UserSettingsRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// QA tests (G3FR-369): recommendation strategies (subjects, programme, mutual friends) and the
// decorators that leave out yourself, friends, pending requests/invitations, private and deactivated users.
// Only users starting with "rec_" are checked, so data from other test classes does not matter.
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestPropertySource(properties = "rooms.scheduler.enabled=false")
class RecommendationIntegrationTest {

    private static final String PI = "Programsko inženjerstvo";

    @Autowired private MockMvc mockMvc;
    @Autowired private UserRepository userRepository;
    @Autowired private ProfileRepository profileRepository;
    @Autowired private SubjectRepository subjectRepository;
    @Autowired private UserSettingsRepository settingsRepository;
    @Autowired private FriendshipRepository friendshipRepository;
    @Autowired private StudyGroupInvitationRepository invitationRepository;

    private final List<Long> created = new ArrayList<>();
    private Subject programming;
    private Subject databases;
    private User me;
    private User ana;
    private User marko;

    @BeforeEach
    void setUp() {
        programming = subjectRepository.findByName("Programiranje").orElseThrow();
        databases = subjectRepository.findByName("Baze podataka").orElseThrow();

        me = user("rec_me", PI, 3, programming, databases);
        ana = user("rec_ana", PI, 3, programming, databases);     // 2 shared subjects, same year
        marko = user("rec_marko", PI, 2, programming);             // 1 shared subject, other year
        user("rec_other", "Računarstvo", 1);                        // nothing in common

        User hidden = user("rec_private", PI, 3, programming);
        setPrivate(hidden);
        User friend = user("rec_friend", PI, 3, programming);
        friends(me, friend, true);
        User requested = user("rec_requested", PI, 3, programming);
        friends(requested, me, false);
        User inactive = user("rec_inactive", PI, 3, programming);
        inactive.deactivate();
        userRepository.save(inactive);
    }

    @AfterEach
    void tearDown() {
        invitationRepository.deleteAll();
        friendshipRepository.deleteAll();
        settingsRepository.deleteAllById(created);
        profileRepository.deleteAllById(created);
        userRepository.deleteAllById(created);
        created.clear();
    }

    private User user(String username, String program, int year, Subject... subjects) {
        User u = new User();
        u.setEmail(username + "@example.com");
        u.setUsername(username);
        u.setPasswordHash("hash");
        u = userRepository.save(u);
        created.add(u.getId());

        Profile profile = new Profile();
        profile.setUser(u);
        profile.setFirstName(username);
        profile.setLastName("Test");
        profile.setStudyProgram(program);
        profile.setStudyYear(year);
        profile.setSubjects(new HashSet<>(Set.of(subjects)));
        profileRepository.save(profile);
        return u;
    }

    private void setPrivate(User user) {
        UserSettings settings = new UserSettings();
        settings.setUser(user);
        settings.setVisibility(ProfileVisibility.PRIVATE);
        settingsRepository.save(settings);
    }

    private void friends(User requester, User addressee, boolean accepted) {
        Friendship f = new Friendship(requester, addressee, Instant.now());
        if (accepted) {
            f.accept(Instant.now());
        }
        friendshipRepository.save(f);
    }

    // Usernames of our test users, in the order the server returned them
    private List<String> recommended(User user, String basis) throws Exception {
        String body = mockMvc.perform(get("/api/users/" + user.getId() + "/recommendations")
                        .param("basis", basis).param("limit", "20"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        List<String> usernames = JsonPath.read(body, "$[*].username");
        return usernames.stream().filter(name -> name.startsWith("rec_")).toList();
    }

    @Test
    void sharedSubjectsStrategyRanksByNumberOfSharedSubjects() throws Exception {
        assertThat(recommended(me, "subjects")).containsExactly("rec_ana", "rec_marko");
    }

    @Test
    void sharedSubjectsReasonListsTheSubjects() throws Exception {
        mockMvc.perform(get("/api/users/" + me.getId() + "/recommendations").param("basis", "subjects"))
                .andExpect(jsonPath("$[0].username").value("rec_ana"))
                .andExpect(jsonPath("$[0].reason").value("Zajednički predmeti: Baze podataka, Programiranje"))
                .andExpect(jsonPath("$[0].studyProgram").value(PI))
                .andExpect(jsonPath("$[0].studyYear").value(3));
    }

    @Test
    void studyProgramStrategyPutsTheSameYearFirst() throws Exception {
        assertThat(recommended(me, "program")).containsExactly("rec_ana", "rec_marko");
    }

    @Test
    void mutualFriendsStrategyFindsFriendsOfFriends() throws Exception {
        User friend = userRepository.findAll().stream()
                .filter(u -> u.getUsername().equals("rec_friend")).findFirst().orElseThrow();
        friends(friend, marko, true);

        assertThat(recommended(me, "friends")).containsExactly("rec_marko");
    }

    @Test
    void defaultBasisIsSharedSubjects() throws Exception {
        mockMvc.perform(get("/api/users/" + me.getId() + "/recommendations"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].username").value("rec_ana"));
    }

    @Test
    void decoratorsLeaveOutFriendsRequestsPrivateAndInactiveUsers() throws Exception {
        List<String> all = new ArrayList<>(recommended(me, "subjects"));
        all.addAll(recommended(me, "program"));

        assertThat(all).doesNotContain("rec_me", "rec_friend", "rec_requested", "rec_private", "rec_inactive");
    }

    @Test
    void userWithPendingStudyInvitationIsLeftOutForBothSides() throws Exception {
        invitationRepository.save(StudyGroupInvitation.builder().from(me).to(ana).sentAt(Instant.now()).build());

        assertThat(recommended(me, "subjects")).containsExactly("rec_marko");
        assertThat(recommended(ana, "subjects")).doesNotContain("rec_me");
    }

    @Test
    void userStaysLeftOutAfterTheInvitationIsAnswered() throws Exception {
        StudyGroupInvitation accepted = StudyGroupInvitation.builder().from(me).to(ana).sentAt(Instant.now()).build();
        accepted.accept(Instant.now());
        invitationRepository.save(accepted);
        StudyGroupInvitation rejected = StudyGroupInvitation.builder().from(marko).to(me).sentAt(Instant.now()).build();
        rejected.reject(Instant.now());
        invitationRepository.save(rejected);

        assertThat(recommended(me, "subjects")).isEmpty();
    }

    @Test
    void limitIsRespected() throws Exception {
        mockMvc.perform(get("/api/users/" + me.getId() + "/recommendations").param("limit", "1"))
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void unknownBasisReturns400() throws Exception {
        mockMvc.perform(get("/api/users/" + me.getId() + "/recommendations").param("basis", "horoscope"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Unknown recommendation basis"));
    }

    @Test
    void unknownUserReturns404() throws Exception {
        mockMvc.perform(get("/api/users/999999/recommendations")).andExpect(status().isNotFound());
    }
}

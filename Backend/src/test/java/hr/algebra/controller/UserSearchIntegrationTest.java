package hr.algebra.controller;

import hr.algebra.model.Friendship;
import hr.algebra.model.Profile;
import hr.algebra.model.ProfileVisibility;
import hr.algebra.model.Subject;
import hr.algebra.model.User;
import hr.algebra.model.UserSettings;
import hr.algebra.repository.FriendshipRepository;
import hr.algebra.repository.ProfileRepository;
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
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// QA tests (G3FR-365): user search, every filter, pagination and profile visibility (US-12).
// All test users start with "srch_", and every search includes q=srch, so users created
// by other test classes never get mixed into the results.
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestPropertySource(properties = "rooms.scheduler.enabled=false")
class UserSearchIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private UserRepository userRepository;
    @Autowired private ProfileRepository profileRepository;
    @Autowired private SubjectRepository subjectRepository;
    @Autowired private UserSettingsRepository settingsRepository;
    @Autowired private FriendshipRepository friendshipRepository;

    private final List<Long> created = new ArrayList<>();
    private final List<Long> friendships = new ArrayList<>();

    private Long viewer;
    private Long ana;
    private Long marko;
    private Long ivana;
    private Long noProfile;
    private Long programmingId;
    private Long databasesId;

    @BeforeEach
    void setUp() {
        programmingId = subjectRepository.findByName("Programiranje").orElseThrow().getId();
        databasesId = subjectRepository.findByName("Baze podataka").orElseThrow().getId();

        viewer = saveUser("srch_viewer");
        ana = saveUser("srch_ana");
        marko = saveUser("srch_marko");
        ivana = saveUser("srch_ivana");
        noProfile = saveUser("srch_zoran");

        saveProfile(ana, "Ana", "Horvat", "Programsko inženjerstvo", 3, programmingId);
        saveProfile(marko, "Marko", "Kovač", "Računarstvo", 2, databasesId);
        saveProfile(ivana, "Ivana", "Babić", "Programsko inženjerstvo", 3, programmingId);
        setVisibility(ivana, ProfileVisibility.PRIVATE);
    }

    @AfterEach
    void tearDown() {
        friendshipRepository.deleteAllById(friendships);
        friendships.clear();
        settingsRepository.deleteAllById(created);
        profileRepository.deleteAllById(created);
        userRepository.deleteAllById(created);
        created.clear();
    }

    private Long saveUser(String username) {
        User user = new User();
        user.setEmail(username + "@example.com");
        user.setUsername(username);
        user.setPasswordHash("hash");
        Long id = userRepository.save(user).getId();
        created.add(id);
        return id;
    }

    private void saveProfile(Long userId, String first, String last, String program, int year, Long subjectId) {
        Profile profile = new Profile();
        profile.setUser(userRepository.findById(userId).orElseThrow());
        profile.setFirstName(first);
        profile.setLastName(last);
        profile.setStudyProgram(program);
        profile.setStudyYear(year);
        Subject subject = subjectRepository.findById(subjectId).orElseThrow();
        profile.setSubjects(Set.of(subject));
        profileRepository.save(profile);
    }

    private void setVisibility(Long userId, ProfileVisibility visibility) {
        UserSettings settings = new UserSettings();
        settings.setUser(userRepository.findById(userId).orElseThrow());
        settings.setVisibility(visibility);
        settingsRepository.save(settings);
    }

    private void makeFriends(Long requesterId, Long addresseeId, boolean accepted) {
        Friendship friendship = new Friendship(
                userRepository.findById(requesterId).orElseThrow(),
                userRepository.findById(addresseeId).orElseThrow(),
                Instant.now());
        if (accepted) {
            friendship.accept(Instant.now());
        }
        friendships.add(friendshipRepository.save(friendship).getId());
    }

    private ResultActions search(Long userId, String... params) throws Exception {
        MockHttpServletRequestBuilder request = get("/api/users/" + userId + "/search");
        for (int i = 0; i < params.length; i += 2) {
            request = request.param(params[i], params[i + 1]);
        }
        return mockMvc.perform(request);
    }

    // ---------- text search ----------

    @Test
    void findsUsersByPartOfUsernameIgnoringCase() throws Exception {
        search(viewer, "q", "SRCH_MAR")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.results[*].username", contains("srch_marko")));
    }

    @Test
    void findsUsersByFirstLastOrFullName() throws Exception {
        search(viewer, "q", "horvat").andExpect(jsonPath("$.results[*].username", contains("srch_ana")));
        search(viewer, "q", "ana horvat").andExpect(jsonPath("$.results[*].username", contains("srch_ana")));
        search(viewer, "q", "Kova").andExpect(jsonPath("$.results[*].username", contains("srch_marko")));
    }

    @Test
    void returnsProfileDataAndNullsForUsersWithoutProfile() throws Exception {
        search(viewer, "q", "srch_ana")
                .andExpect(jsonPath("$.results[0].userId").value(ana))
                .andExpect(jsonPath("$.results[0].firstName").value("Ana"))
                .andExpect(jsonPath("$.results[0].studyProgram").value("Programsko inženjerstvo"))
                .andExpect(jsonPath("$.results[0].studyYear").value(3));

        search(viewer, "q", "srch_zoran")
                .andExpect(jsonPath("$.results[0].userId").value(noProfile))
                .andExpect(jsonPath("$.results[0].firstName").value(nullValue()));
    }

    @Test
    void wildcardCharactersAreSearchedLiterally() throws Exception {
        search(viewer, "q", "srch%").andExpect(jsonPath("$.results", empty()));
        search(viewer, "q", "srch_").andExpect(jsonPath("$.results", hasSize(3)));
    }

    @Test
    void neverReturnsTheViewer() throws Exception {
        search(viewer, "q", "srch")
                .andExpect(jsonPath("$.results[*].userId", not(hasItem(viewer.intValue()))));
    }

    @Test
    void blankQueryIsIgnored() throws Exception {
        search(viewer, "q", "   ", "studyYear", "2", "subjectId", databasesId.toString())
                .andExpect(jsonPath("$.results[*].username", hasItem("srch_marko")));
    }

    // ---------- filters ----------

    @Test
    void filtersByStudyProgramIgnoringCase() throws Exception {
        search(viewer, "q", "srch", "studyProgram", "računarstvo")
                .andExpect(jsonPath("$.results[*].username", contains("srch_marko")));
    }

    @Test
    void filtersByStudyYear() throws Exception {
        search(viewer, "q", "srch", "studyYear", "3")
                .andExpect(jsonPath("$.results[*].username", contains("srch_ana")));
    }

    @Test
    void filtersBySubject() throws Exception {
        search(viewer, "q", "srch", "subjectId", databasesId.toString())
                .andExpect(jsonPath("$.results[*].username", contains("srch_marko")));
    }

    @Test
    void combinesFilters() throws Exception {
        search(viewer, "q", "srch", "studyProgram", "Programsko inženjerstvo", "studyYear", "3",
                "subjectId", programmingId.toString())
                .andExpect(jsonPath("$.results[*].username", contains("srch_ana")));

        search(viewer, "q", "srch", "studyProgram", "Računarstvo", "studyYear", "3")
                .andExpect(jsonPath("$.results", empty()));
    }

    @Test
    void usersWithoutProfileDoNotMatchProfileFilters() throws Exception {
        search(viewer, "q", "srch_zoran", "studyYear", "1").andExpect(jsonPath("$.results", empty()));
    }

    // ---------- visibility (US-12) ----------

    @Test
    void privateProfilesAreHiddenFromStrangersEvenWhenSearchedExactly() throws Exception {
        search(viewer, "q", "srch_ivana").andExpect(jsonPath("$.results", empty()));
        search(viewer, "q", "Babić").andExpect(jsonPath("$.results", empty()));
    }

    @Test
    void friendsCanFindPrivateProfiles() throws Exception {
        makeFriends(viewer, ivana, true);

        search(viewer, "q", "srch_ivana").andExpect(jsonPath("$.results[*].username", contains("srch_ivana")));
        search(viewer, "q", "Babić").andExpect(jsonPath("$.results[*].username", contains("srch_ivana")));
    }

    @Test
    void friendshipWorksInBothDirections() throws Exception {
        makeFriends(ivana, viewer, true);

        search(viewer, "q", "srch_ivana").andExpect(jsonPath("$.results", hasSize(1)));
    }

    @Test
    void pendingFriendRequestIsNotEnoughToFindPrivateProfile() throws Exception {
        makeFriends(viewer, ivana, false);

        search(viewer, "q", "srch_ivana").andExpect(jsonPath("$.results", empty()));
    }

    @Test
    void friendOfSomeoneElseCannotFindPrivateProfile() throws Exception {
        makeFriends(ana, ivana, true);

        search(viewer, "q", "srch_ivana").andExpect(jsonPath("$.results", empty()));
        search(ana, "q", "srch_ivana").andExpect(jsonPath("$.results", hasSize(1)));
    }

    @Test
    void profileBecomesFindableAgainWhenMadePublic() throws Exception {
        UserSettings settings = settingsRepository.findById(ivana).orElseThrow();
        settings.setVisibility(ProfileVisibility.PUBLIC);
        settingsRepository.save(settings);

        search(viewer, "q", "srch_ivana").andExpect(jsonPath("$.results[*].username", contains("srch_ivana")));
    }

    @Test
    void usersWhoNeverChangedTheSettingArePublic() throws Exception {
        search(viewer, "q", "srch_ana").andExpect(jsonPath("$.results", hasSize(1)));
    }

    // ---------- pagination ----------

    @Test
    void returnsResultsPageByPageSortedByUsername() throws Exception {
        // visible srch_ users except the viewer: ana, marko, zoran (ivana is private)
        search(viewer, "q", "srch", "size", "2")
                .andExpect(jsonPath("$.results[*].username", contains("srch_ana", "srch_marko")))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(2))
                .andExpect(jsonPath("$.totalResults").value(3))
                .andExpect(jsonPath("$.totalPages").value(2));

        search(viewer, "q", "srch", "size", "2", "page", "1")
                .andExpect(jsonPath("$.results[*].username", contains("srch_zoran")))
                .andExpect(jsonPath("$.page").value(1));
    }

    @Test
    void pageAfterTheLastOneIsEmpty() throws Exception {
        search(viewer, "q", "srch", "size", "2", "page", "5")
                .andExpect(jsonPath("$.results", empty()))
                .andExpect(jsonPath("$.totalResults").value(3));
    }

    @Test
    void invalidPageAndSizeAreCorrected() throws Exception {
        search(viewer, "q", "srch", "page", "-3", "size", "1000")
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(50));

        search(viewer, "q", "srch", "size", "0").andExpect(jsonPath("$.size").value(1));
    }

    // ---------- errors ----------

    @Test
    void unknownViewerReturns404() throws Exception {
        search(999_999L, "q", "srch").andExpect(status().isNotFound());
    }

    @Test
    void nonNumericYearReturns400() throws Exception {
        search(viewer, "studyYear", "treća").andExpect(status().isBadRequest());
    }
}

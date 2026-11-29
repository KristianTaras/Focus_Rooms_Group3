package hr.algebra.service;

import hr.algebra.dto.ProfileRequest;
import hr.algebra.dto.ProfileResponse;
import hr.algebra.exception.InvalidProfileException;
import hr.algebra.exception.ProfileNotFoundException;
import hr.algebra.exception.UserNotFoundException;
import hr.algebra.model.Profile;
import hr.algebra.model.Subject;
import hr.algebra.model.User;
import hr.algebra.repository.ProfileRepository;
import hr.algebra.repository.SubjectRepository;
import hr.algebra.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProfileServiceTest {

    @Mock private ProfileRepository profiles;
    @Mock private UserRepository users;
    @Mock private SubjectRepository subjects;

    @InjectMocks private ProfileService service;

    private User user;
    private Subject databases;
    private Subject web;

    @BeforeEach
    void setUp() {
        user = new User();
        user.setId(7L);
        user.setEmail("emma.wilson@example.com");
        user.setUsername("emma_w");

        databases = subject(1L, "Databases");
        web = subject(2L, "Web technologies");
    }

    private Subject subject(Long id, String name) {
        Subject s = new Subject();
        s.setName(name);
        try {
            var f = Subject.class.getDeclaredField("id");
            f.setAccessible(true);
            f.set(s, id);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
        return s;
    }

    private ProfileRequest request(Set<Long> subjectIds) {
        return new ProfileRequest("  Emma ", "Wilson", "Software Engineering", 2, subjectIds);
    }

    @Test
    void save_createsProfileForUserWithoutOne() {
        when(users.findById(7L)).thenReturn(Optional.of(user));
        when(subjects.findAllById(Set.of(1L, 2L))).thenReturn(List.of(databases, web));
        when(profiles.findById(7L)).thenReturn(Optional.empty());
        when(profiles.save(any(Profile.class))).thenAnswer(inv -> inv.getArgument(0));

        ProfileResponse response = service.save(7L, request(Set.of(1L, 2L)));

        assertThat(response.firstName()).isEqualTo("Emma");
        assertThat(response.lastName()).isEqualTo("Wilson");
        assertThat(response.studyYear()).isEqualTo(2);
        assertThat(response.subjectIds()).containsExactly(1L, 2L);
        verify(profiles).save(any(Profile.class));
    }

    @Test
    void save_updatesExistingProfile() {
        Profile existing = new Profile();
        existing.setUser(user);
        existing.setFirstName("Old");
        existing.setLastName("Name");
        existing.setStudyProgram("Mathematics");
        existing.setStudyYear(1);
        existing.getSubjects().add(web);

        when(users.findById(7L)).thenReturn(Optional.of(user));
        when(subjects.findAllById(Set.of(1L))).thenReturn(List.of(databases));
        when(profiles.findById(7L)).thenReturn(Optional.of(existing));
        when(profiles.save(existing)).thenReturn(existing);

        ProfileResponse response = service.save(7L, request(Set.of(1L)));

        assertThat(response.firstName()).isEqualTo("Emma");
        assertThat(response.studyProgram()).isEqualTo("Software Engineering");
        assertThat(response.subjectIds()).containsExactly(1L);
    }

    @Test
    void save_throwsWhenUserDoesNotExist() {
        when(users.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.save(99L, request(Set.of(1L))))
                .isInstanceOf(UserNotFoundException.class);
        verify(profiles, never()).save(any());
    }

    @Test
    void save_throwsWhenSubjectDoesNotExist() {
        when(users.findById(7L)).thenReturn(Optional.of(user));
        when(subjects.findAllById(Set.of(1L, 500L))).thenReturn(List.of(databases));

        assertThatThrownBy(() -> service.save(7L, request(Set.of(1L, 500L))))
                .isInstanceOf(InvalidProfileException.class)
                .hasMessage("Unknown subject selected");
        verify(profiles, never()).save(any());
    }

    @Test
    void get_throwsWhenProfileDoesNotExist() {
        when(profiles.findById(7L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.get(7L)).isInstanceOf(ProfileNotFoundException.class);
    }
}

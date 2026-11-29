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
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class ProfileService {

    private final ProfileRepository profiles;
    private final UserRepository users;
    private final SubjectRepository subjects;

    public ProfileService(ProfileRepository profiles, UserRepository users, SubjectRepository subjects) {
        this.profiles = profiles;
        this.users = users;
        this.subjects = subjects;
    }

    @Transactional(readOnly = true)
    public ProfileResponse get(Long userId) {
        Profile profile = profiles.findById(userId).orElseThrow(ProfileNotFoundException::new);
        return ProfileResponse.from(profile);
    }

    // Creates the profile on first save, otherwise updates the existing one
    @Transactional
    public ProfileResponse save(Long userId, ProfileRequest r) {
        User user = users.findById(userId).orElseThrow(UserNotFoundException::new);

        List<Subject> found = subjects.findAllById(r.subjectIds());
        if (found.size() != r.subjectIds().size()) {
            throw new InvalidProfileException("Unknown subject selected");
        }

        Profile profile = profiles.findById(userId).orElseGet(() -> {
            Profile p = new Profile();
            p.setUser(user);
            return p;
        });
        profile.setFirstName(r.firstName().trim());
        profile.setLastName(r.lastName().trim());
        profile.setStudyProgram(r.studyProgram().trim());
        profile.setStudyYear(r.studyYear());
        Set<Subject> selected = new HashSet<>(found);
        profile.setSubjects(selected);

        return ProfileResponse.from(profiles.save(profile));
    }
}

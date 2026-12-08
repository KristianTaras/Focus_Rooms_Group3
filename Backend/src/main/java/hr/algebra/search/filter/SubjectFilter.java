package hr.algebra.search.filter;

import hr.algebra.model.Profile;
import hr.algebra.model.Subject;
import hr.algebra.model.User;
import hr.algebra.search.UserSearchCriteria;
import jakarta.persistence.criteria.Join;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Component;

// Users who listed the given subject in their profile
@Component
public class SubjectFilter implements UserSearchFilter {

    @Override
    public boolean appliesTo(UserSearchCriteria criteria) {
        return criteria.subjectId() != null;
    }

    @Override
    public Specification<User> toSpecification(UserSearchCriteria criteria) {
        Long subjectId = criteria.subjectId();
        return ProfileConditions.profileMatches((profile, cb) -> {
            Join<Profile, Subject> subject = profile.join("subjects");
            return cb.equal(subject.get("id"), subjectId);
        });
    }
}

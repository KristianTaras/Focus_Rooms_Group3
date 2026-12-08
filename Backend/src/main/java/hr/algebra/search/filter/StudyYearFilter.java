package hr.algebra.search.filter;

import hr.algebra.model.User;
import hr.algebra.search.UserSearchCriteria;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Component;

@Component
public class StudyYearFilter implements UserSearchFilter {

    @Override
    public boolean appliesTo(UserSearchCriteria criteria) {
        return criteria.studyYear() != null;
    }

    @Override
    public Specification<User> toSpecification(UserSearchCriteria criteria) {
        Integer year = criteria.studyYear();
        return ProfileConditions.profileMatches((profile, cb) -> cb.equal(profile.get("studyYear"), year));
    }
}

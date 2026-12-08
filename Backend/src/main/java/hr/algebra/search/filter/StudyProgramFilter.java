package hr.algebra.search.filter;

import hr.algebra.model.User;
import hr.algebra.search.UserSearchCriteria;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Component;

import java.util.Locale;

@Component
public class StudyProgramFilter implements UserSearchFilter {

    @Override
    public boolean appliesTo(UserSearchCriteria criteria) {
        return criteria.studyProgram() != null;
    }

    @Override
    public Specification<User> toSpecification(UserSearchCriteria criteria) {
        String program = criteria.studyProgram().toLowerCase(Locale.ROOT);
        return ProfileConditions.profileMatches((profile, cb) ->
                cb.equal(cb.lower(profile.<String>get("studyProgram")), program));
    }
}

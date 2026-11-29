package hr.algebra.dto;

import hr.algebra.model.Profile;
import hr.algebra.model.Subject;

import java.util.Comparator;
import java.util.List;

public record ProfileResponse(
        Long userId,
        String firstName,
        String lastName,
        String studyProgram,
        int studyYear,
        List<Long> subjectIds
) {
    public static ProfileResponse from(Profile p) {
        List<Long> ids = p.getSubjects().stream()
                .map(Subject::getId)
                .sorted(Comparator.naturalOrder())
                .toList();
        return new ProfileResponse(p.getId(), p.getFirstName(), p.getLastName(),
                p.getStudyProgram(), p.getStudyYear(), ids);
    }
}

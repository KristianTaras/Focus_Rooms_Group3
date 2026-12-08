package hr.algebra.search;

// Everything one search needs, already cleaned up: blank texts become null,
// page is never negative and size stays between 1 and MAX_SIZE.
public record UserSearchCriteria(
        Long viewerId,
        String query,
        String studyProgram,
        Integer studyYear,
        Long subjectId,
        int page,
        int size) {

    public static final int DEFAULT_SIZE = 10;
    public static final int MAX_SIZE = 50;

    public static UserSearchCriteria of(Long viewerId, String query, String studyProgram,
                                        Integer studyYear, Long subjectId, Integer page, Integer size) {
        return new UserSearchCriteria(
                viewerId,
                blankToNull(query),
                blankToNull(studyProgram),
                studyYear,
                subjectId,
                page == null ? 0 : Math.max(0, page),
                size == null ? DEFAULT_SIZE : Math.min(MAX_SIZE, Math.max(1, size)));
    }

    private static String blankToNull(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}

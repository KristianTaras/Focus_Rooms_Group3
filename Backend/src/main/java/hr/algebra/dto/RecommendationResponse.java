package hr.algebra.dto;

// One card in "Ljudi koje možda poznaješ"; profile fields are null if the user has no profile
public record RecommendationResponse(
        Long userId,
        String username,
        String firstName,
        String lastName,
        String studyProgram,
        Integer studyYear,
        String reason) {}

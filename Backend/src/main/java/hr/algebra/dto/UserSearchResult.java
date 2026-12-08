package hr.algebra.dto;

// One user in the search results; profile fields are null if the user has not filled in the profile yet
public record UserSearchResult(
        Long userId,
        String username,
        String firstName,
        String lastName,
        String studyProgram,
        Integer studyYear) {}

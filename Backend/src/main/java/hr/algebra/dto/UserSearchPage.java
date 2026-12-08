package hr.algebra.dto;

import java.util.List;

// One page of search results; page is counted from 0
public record UserSearchPage(
        List<UserSearchResult> results,
        int page,
        int size,
        long totalResults,
        int totalPages) {}

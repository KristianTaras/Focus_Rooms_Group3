package hr.algebra.dto;

import java.util.List;

// One page of the room history; page is counted from 0
public record RoomHistoryPage(
        List<RoomHistoryItem> results,
        int page,
        int size,
        long totalResults,
        int totalPages) {}

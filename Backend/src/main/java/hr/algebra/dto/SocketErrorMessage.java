package hr.algebra.dto;

// Sent to /topic/users/{userId}/errors when a room action fails
public record SocketErrorMessage(String error) {}

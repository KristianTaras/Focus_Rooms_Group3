package hr.algebra.dto;

import hr.algebra.model.User;
import hr.algebra.model.UserRole;

public record UserResponse(long id, String username, String email, UserRole role) {
    public static UserResponse from (User u){
        return new UserResponse(u.getId(), u.getUsername(), u.getEmail(), u.getRole());
    }
}

package hr.algebra.dto;

import hr.algebra.service.StoredAvatar;

import java.time.Instant;

// url contains a version parameter so the browser loads the new image after a change
public record AvatarResponse(Long userId, String contentType, long size, Instant updatedAt, String url) {

    public static AvatarResponse from(StoredAvatar avatar) {
        String url = "/api/users/" + avatar.userId() + "/avatar?v=" + avatar.updatedAt().toEpochMilli();
        return new AvatarResponse(avatar.userId(), avatar.contentType(), avatar.data().length,
                avatar.updatedAt(), url);
    }
}

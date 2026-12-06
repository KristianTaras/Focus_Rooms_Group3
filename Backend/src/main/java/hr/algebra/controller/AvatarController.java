package hr.algebra.controller;

import hr.algebra.dto.AvatarResponse;
import hr.algebra.service.AvatarService;
import hr.algebra.service.StoredAvatar;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

@RestController
@RequestMapping("/api/users/{userId}/avatar")
public class AvatarController {

    private final AvatarService avatars;

    public AvatarController(AvatarService avatars) { this.avatars = avatars; }

    // multipart/form-data with the image in the "file" field
    @PutMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public AvatarResponse upload(@PathVariable Long userId, @RequestParam("file") MultipartFile file) throws IOException {
        return avatars.upload(userId, file.getBytes());
    }

    @GetMapping
    public ResponseEntity<byte[]> get(@PathVariable Long userId) {
        StoredAvatar avatar = avatars.get(userId);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(avatar.contentType()))
                .cacheControl(CacheControl.noCache())
                .body(avatar.data());
    }

    @DeleteMapping
    public ResponseEntity<Void> delete(@PathVariable Long userId) {
        avatars.delete(userId);
        return ResponseEntity.noContent().build();
    }
}

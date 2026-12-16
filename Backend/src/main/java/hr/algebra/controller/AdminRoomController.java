package hr.algebra.controller;

import hr.algebra.admin.AdminRoomService;
import hr.algebra.dto.AdminRoomItem;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/users/{userId}/admin/rooms")
public class AdminRoomController {

    private final AdminRoomService adminRooms;

    public AdminRoomController(AdminRoomService adminRooms) {
        this.adminRooms = adminRooms;
    }

    @GetMapping
    public List<AdminRoomItem> rooms(@PathVariable Long userId,
                                     @RequestParam(required = false) String status) {
        return adminRooms.rooms(userId, status);
    }
}

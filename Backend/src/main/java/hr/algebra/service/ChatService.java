package hr.algebra.service;

import hr.algebra.dto.ChatHistoryMessage;
import hr.algebra.dto.ChatMessage;
import hr.algebra.exception.ChatException;
import hr.algebra.exception.UserNotFoundException;
import hr.algebra.model.Message;
import hr.algebra.model.Room;
import hr.algebra.model.RoomStatus;
import hr.algebra.model.User;
import hr.algebra.repository.MessageRepository;
import hr.algebra.repository.RoomParticipantRepository;
import hr.algebra.repository.RoomRepository;
import hr.algebra.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ChatService {

    public static final int MAX_LENGTH = 1000;

    private final MessageRepository messages;
    private final RoomRepository rooms;
    private final UserRepository users;
    private final RoomParticipantRepository participants;

    public ChatService(MessageRepository messages, RoomRepository rooms, UserRepository users,
                       RoomParticipantRepository participants) {
        this.messages = messages;
        this.rooms = rooms;
        this.users = users;
        this.participants = participants;
    }

    // Only someone who joined the room can write, and only while the room is active
    @Transactional
    public ChatMessage send(Long roomId, Long userId, String content) {
        Room room = rooms.findById(roomId).orElseThrow(() -> new ChatException("Room not found"));
        if (room.getStatus() != RoomStatus.ACTIVE) {
            throw new ChatException("Room is not active");
        }
        if (!participants.existsByRoomIdAndUserId(roomId, userId)) {
            throw new ChatException("You are not in this room");
        }
        String text = content == null ? "" : content.trim();
        if (text.isEmpty()) {
            throw new ChatException("Message is empty");
        }
        if (text.length() > MAX_LENGTH) {
            throw new ChatException("Message is too long");
        }
        User sender = users.findById(userId).orElseThrow(UserNotFoundException::new);

        Message message = new Message();
        message.setRoom(room);
        message.setSender(sender);
        message.setContent(text);
        return ChatMessage.from(messages.save(message));
    }

    @Transactional(readOnly = true)
    public ChatHistoryMessage history(Long roomId, Long userId) {
        if (!participants.existsByRoomIdAndUserId(roomId, userId)) {
            throw new ChatException("You are not in this room");
        }
        return ChatHistoryMessage.of(roomId, messages.findByRoomIdOrderBySentAtAsc(roomId).stream()
                .map(ChatMessage::from)
                .toList());
    }
}

package com.example.chatapp.controller;

import com.example.chatapp.model.ChatRoom;
import com.example.chatapp.model.Message;
import com.example.chatapp.service.ChatService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/chatapp")
@RequiredArgsConstructor
public class ChatController {

    private final ChatService chatService;

    @PostMapping("/chatrooms")
    public ResponseEntity<Map<String, String>> createChatRoom(@RequestBody ChatRoom chatRoom) {
        chatService.createChatRoom(chatRoom.getName());
        Map<String, String> response = new HashMap<>();
        response.put("message", "Chat room '" + chatRoom.getName() + "' created successfully.");
        response.put("roomId", chatRoom.getName());
        response.put("status", "success");
        return ResponseEntity.ok(response);
    }

    @PostMapping("/chatrooms/{roomId}/join")
    public ResponseEntity<Map<String, String>> joinChatRoom(@PathVariable String roomId,
            @RequestBody Map<String, String> request) {
        String participant = request.get("participant");
        chatService.joinChatRoom(roomId, participant);
        Map<String, String> response = new HashMap<>();
        response.put("message", "User '" + participant + "' joined chat room '" + roomId + "'.");
        response.put("status", "success");
        return ResponseEntity.ok(response);
    }

    @PostMapping("/chatrooms/{roomId}/messages")
    public ResponseEntity<Map<String, String>> sendMessage(@PathVariable String roomId, @RequestBody Message message) {
        chatService.sendMessage(roomId, message);
        Map<String, String> response = new HashMap<>();
        response.put("message", "Message sent successfully.");
        response.put("status", "success");
        return ResponseEntity.ok(response);
    }

    @GetMapping("/chatrooms/{roomId}/messages")
    public ResponseEntity<Map<String, List<Message>>> getChatHistory(@PathVariable String roomId,
            @RequestParam(defaultValue = "10") int limit) {
        List<Message> history = chatService.getChatHistory(roomId, limit);
        return ResponseEntity.ok(Collections.singletonMap("messages", history));
    }
}

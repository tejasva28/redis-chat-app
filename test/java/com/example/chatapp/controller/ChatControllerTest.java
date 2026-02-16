package com.example.chatapp.controller;

import com.example.chatapp.model.ChatRoom;
import com.example.chatapp.model.Message;
import com.example.chatapp.service.ChatService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Collections;
import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;

import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ChatController.class)
class ChatControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ChatService chatService;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void createChatRoom_Success() throws Exception {
        ChatRoom room = new ChatRoom();
        room.setName("general");

        when(chatService.createChatRoom("general")).thenReturn(room);

        mockMvc.perform(post("/api/chatapp/chatrooms")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(room)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("success"))
                .andExpect(jsonPath("$.roomId").value("general"));
    }

    @Test
    void joinChatRoom_Success() throws Exception {
        Map<String, String> request = Collections.singletonMap("participant", "user1");

        doNothing().when(chatService).joinChatRoom("general", "user1");

        mockMvc.perform(post("/api/chatapp/chatrooms/general/join")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("success"))
                .andExpect(jsonPath("$.message").value("User 'user1' joined chat room 'general'."));
    }

    @Test
    void sendMessage_Success() throws Exception {
        Message message = new Message();
        message.setParticipant("user1");
        message.setMessage("Hello");

        doNothing().when(chatService).sendMessage(eq("general"), any(Message.class));

        mockMvc.perform(post("/api/chatapp/chatrooms/general/messages")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(message)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("success"));
    }

    @Test
    void getChatHistory_Success() throws Exception {
        Message message = new Message();
        message.setParticipant("user1");
        message.setMessage("Hello");

        when(chatService.getChatHistory("general", 10)).thenReturn(List.of(message));

        mockMvc.perform(get("/api/chatapp/chatrooms/general/messages?limit=10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.messages[0].message").value("Hello"));
    }
}

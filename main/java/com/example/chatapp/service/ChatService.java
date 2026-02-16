package com.example.chatapp.service;

import com.example.chatapp.model.ChatRoom;
import com.example.chatapp.model.Message;

import java.util.List;

public interface ChatService {
    ChatRoom createChatRoom(String roomName);

    void joinChatRoom(String roomId, String participant);

    void sendMessage(String roomId, Message message);

    List<Message> getChatHistory(String roomId, int limit);
}

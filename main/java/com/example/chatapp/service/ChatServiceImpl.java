package com.example.chatapp.service;

import com.example.chatapp.exception.DuplicateRoomException;
import com.example.chatapp.exception.RoomNotFoundException;
import com.example.chatapp.model.ChatRoom;
import com.example.chatapp.model.Message;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;

import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.listener.ChannelTopic;
import org.springframework.data.redis.listener.RedisMessageListenerContainer;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ChatServiceImpl implements ChatService {

    private final RedisTemplate<String, Object> redisTemplate;
    private final RedisMessageListenerContainer redisMessageListenerContainer;
    private final RedisSubscriber redisSubscriber;
    private final ObjectMapper objectMapper;

    private static final String ROOM_KEY_PREFIX = "chatroom:";
    private static final String ROOM_PARTICIPANTS_PREFIX = "chatroom:participants:";
    private static final String ROOM_MESSAGES_PREFIX = "chatroom:messages:";

    @Override
    public ChatRoom createChatRoom(String roomName) {
        String roomKey = ROOM_KEY_PREFIX + roomName;
        if (Boolean.TRUE.equals(redisTemplate.hasKey(roomKey))) {
            throw new DuplicateRoomException("Chat room '" + roomName + "' already exists.");
        }

        ChatRoom chatRoom = new ChatRoom();
        chatRoom.setRoomId(roomName);
        chatRoom.setName(roomName);

        redisTemplate.opsForHash().put(roomKey, "name", roomName);
        redisTemplate.opsForHash().put(roomKey, "id", roomName); // Storing ID as well

        log.info("Chat room '{}' created successfully.", roomName);
        return chatRoom;
    }

    @Override
    public void joinChatRoom(String roomId, String participant) {
        String roomKey = ROOM_KEY_PREFIX + roomId;
        if (Boolean.FALSE.equals(redisTemplate.hasKey(roomKey))) {
            throw new RoomNotFoundException("Chat room '" + roomId + "' not found.");
        }

        String participantsKey = ROOM_PARTICIPANTS_PREFIX + roomId;
        redisTemplate.opsForSet().add(participantsKey, participant);

        // Subscribe to instances. In a real clustered app, this might be tricky,
        // but for this assignment, we use the container to subscribe to the channel.
        // Channel topic is the room ID.
        redisMessageListenerContainer.addMessageListener(redisSubscriber, new ChannelTopic(roomId));

        log.info("User '{}' joined chat room '{}'.", participant, roomId);
    }

    @Override
    public void sendMessage(String roomId, Message message) {
        String roomKey = ROOM_KEY_PREFIX + roomId;
        if (Boolean.FALSE.equals(redisTemplate.hasKey(roomKey))) {
            throw new RoomNotFoundException("Chat room '" + roomId + "' not found.");
        }

        String messagesKey = ROOM_MESSAGES_PREFIX + roomId;
        redisTemplate.opsForList().rightPush(messagesKey, message);

        // Publish to Pub/Sub
        redisTemplate.convertAndSend(roomId, message);
        log.info("Message sent to room '{}': {}", roomId, message);
    }

    @Override
    public List<Message> getChatHistory(String roomId, int limit) {
        String roomKey = ROOM_KEY_PREFIX + roomId;
        if (Boolean.FALSE.equals(redisTemplate.hasKey(roomKey))) {
            throw new RoomNotFoundException("Chat room '" + roomId + "' not found.");
        }

        String messagesKey = ROOM_MESSAGES_PREFIX + roomId;
        // Retrieve last N messages. List is 0-indexed.
        // 0 is the first element, -1 is the last element.
        // To get last N, we can use range.
        // However, standard Requirement says "Retrieve the last N messages".
        // simple range 0 to -1 gives all.
        // range -N to -1 gives last N.

        long start = -limit;
        List<Object> rawMessages = redisTemplate.opsForList().range(messagesKey, start, -1);

        if (rawMessages == null) {
            return List.of();
        }

        return rawMessages.stream()
                .map(obj -> objectMapper.convertValue(obj, Message.class))
                .collect(Collectors.toList());
    }
}

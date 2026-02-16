package com.example.chatapp.service;

import com.example.chatapp.exception.DuplicateRoomException;
import com.example.chatapp.model.ChatRoom;

import com.example.chatapp.model.Message;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.HashOperations;
import org.springframework.data.redis.core.ListOperations;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.SetOperations;
import org.springframework.data.redis.listener.ChannelTopic;
import org.springframework.data.redis.listener.RedisMessageListenerContainer;

import java.time.Instant;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ChatServiceTest {

    @Mock
    private RedisTemplate<String, Object> redisTemplate;

    @Mock
    private RedisMessageListenerContainer redisMessageListenerContainer;

    @Mock
    private RedisSubscriber redisSubscriber;

    @Mock
    private HashOperations<String, Object, Object> hashOperations;

    @Mock
    private SetOperations<String, Object> setOperations;

    @Mock
    private ListOperations<String, Object> listOperations;

    @Mock
    private com.fasterxml.jackson.databind.ObjectMapper objectMapper;

    @InjectMocks
    private ChatServiceImpl chatService;

    @BeforeEach
    void setUp() {
        // Lenient mocking for operations to avoid unnecessary stubbing errors if not
        // all are used in every test
        lenient().when(redisTemplate.opsForHash()).thenReturn(hashOperations);
        lenient().when(redisTemplate.opsForSet()).thenReturn(setOperations);
        lenient().when(redisTemplate.opsForList()).thenReturn(listOperations);

        // Mock ObjectMapper behavior
        lenient().when(objectMapper.convertValue(any(), eq(Message.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void createChatRoom_Success() {
        String roomName = "general";
        when(redisTemplate.hasKey("chatroom:" + roomName)).thenReturn(false);

        ChatRoom result = chatService.createChatRoom(roomName);

        Assertions.assertNotNull(result);
        Assertions.assertEquals(roomName, result.getName());
        verify(hashOperations).put(eq("chatroom:" + roomName), eq("name"), eq(roomName));
    }

    @Test
    void createChatRoom_Duplicate() {
        String roomName = "general";
        when(redisTemplate.hasKey("chatroom:" + roomName)).thenReturn(true);

        Assertions.assertThrows(DuplicateRoomException.class, () -> chatService.createChatRoom(roomName));
        verify(hashOperations, never()).put(any(), any(), any());
    }

    @Test
    void joinChatRoom_Success() {
        String roomId = "general";
        String user = "user1";
        when(redisTemplate.hasKey("chatroom:" + roomId)).thenReturn(true);

        chatService.joinChatRoom(roomId, user);

        verify(setOperations).add("chatroom:participants:" + roomId, user);
        verify(redisMessageListenerContainer).addMessageListener(eq(redisSubscriber), any(ChannelTopic.class));
    }

    @Test
    void sendMessage_Success() {
        String roomId = "general";
        Message message = new Message("user1", "Hello", Instant.now());
        when(redisTemplate.hasKey("chatroom:" + roomId)).thenReturn(true);

        chatService.sendMessage(roomId, message);

        verify(listOperations).rightPush("chatroom:messages:" + roomId, message);
        verify(redisTemplate).convertAndSend(roomId, message);
    }

    @Test
    void getChatHistory_Success() {
        String roomId = "general";
        when(redisTemplate.hasKey("chatroom:" + roomId)).thenReturn(true);
        Message message = new Message("user1", "Hello", Instant.now());
        when(listOperations.range("chatroom:messages:" + roomId, -10, -1)).thenReturn(List.of(message));

        List<Message> history = chatService.getChatHistory(roomId, 10);

        Assertions.assertEquals(1, history.size());
        Assertions.assertEquals("Hello", history.get(0).getMessage());
    }
}

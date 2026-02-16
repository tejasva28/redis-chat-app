package com.example.chatapp.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.example.chatapp.model.Message;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.connection.MessageListener;
import org.springframework.stereotype.Service;

import java.io.IOException;

@Slf4j
@Service
public class RedisSubscriber implements MessageListener {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public void onMessage(org.springframework.data.redis.connection.Message message, byte[] pattern) {
        try {
            Message msg = objectMapper.readValue(message.getBody(), Message.class);
            log.info("Received message: {}", msg);
            // Here you could send this message to a WebSocket client if this were a
            // WebSocket app
        } catch (IOException e) {
            log.error("Error parsing message", e);
        }
    }
}

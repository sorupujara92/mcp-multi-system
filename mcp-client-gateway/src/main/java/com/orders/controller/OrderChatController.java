package com.orders.controller;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.mcp.AsyncMcpToolCallbackProvider;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

@RestController
public class OrderChatController {

    private final ChatClient chatClient;

    public OrderChatController(ChatClient.Builder builder, AsyncMcpToolCallbackProvider toolCallbackProvider) {
        this.chatClient = builder
                .defaultToolCallbacks(toolCallbackProvider)
                .build();
    }

    @GetMapping("/ask")
    public Mono<String> askAboutOrder(@RequestParam String question) {
        return Mono.fromCallable(() -> chatClient.prompt()
                .user(question)
                .call()
                .content());
    }
}

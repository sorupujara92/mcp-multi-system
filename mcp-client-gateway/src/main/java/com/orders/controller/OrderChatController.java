package com.orders.controller;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.mcp.AsyncMcpToolCallbackProvider;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;
@RestController
public class OrderChatController {

    private final ChatClient chatClient;
    private final AsyncMcpToolCallbackProvider toolCallbackProvider;
    public OrderChatController(ChatClient.Builder builder, AsyncMcpToolCallbackProvider toolCallbackProvider) {
        this.chatClient = builder.build();
        this.toolCallbackProvider = toolCallbackProvider;
    }

    @GetMapping("/ask")
    public Mono<String> askAboutOrder(@RequestParam String question) {
        return Mono.fromCallable(() ->{
                    return chatClient.prompt()
                    .user(question)
                    .toolCallbacks(toolCallbackProvider)
                    .call()
                    .content();
        }).subscribeOn(Schedulers.boundedElastic());
    }
}

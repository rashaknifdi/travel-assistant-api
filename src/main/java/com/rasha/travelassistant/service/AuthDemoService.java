package com.rasha.travelassistant.service;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

@Service
public class AuthDemoService {

    private final WebClient httpbinClient;

    public AuthDemoService(@Qualifier("httpbinWebClient") WebClient httpbinClient) {
        this.httpbinClient = httpbinClient;
    }

    public Mono<String> demoBearerCall() {
        return httpbinClient
                .get()
                .uri("/bearer")
                .retrieve()
                .bodyToMono(String.class);
    }
}

package com.rasha.travelassistant.controller;

import com.rasha.travelassistant.service.AuthDemoService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

@RestController
public class AuthDemoController {

    private final AuthDemoService authDemoService;

    public AuthDemoController(AuthDemoService authDemoService) {
        this.authDemoService = authDemoService;
    }

    @GetMapping("/api/auth-demo")
    public Mono<String> demoBearer() {
        return authDemoService.demoBearerCall();
    }
}

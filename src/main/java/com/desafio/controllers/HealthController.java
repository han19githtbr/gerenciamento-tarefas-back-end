package com.desafio.controllers;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * Public health-check endpoints so PaaS providers (e.g. Render) receive 200 OK
 * during deploy verification without needing an OAuth2 JWT token.
 */
@RestController
public class HealthController {

    @GetMapping({ "/", "/health" })
    public ResponseEntity<Map<String, String>> health() {
        return ResponseEntity.ok(Map.of(
                "status", "UP",
                "service", "gerenciamento-tarefas-api"));
    }
}

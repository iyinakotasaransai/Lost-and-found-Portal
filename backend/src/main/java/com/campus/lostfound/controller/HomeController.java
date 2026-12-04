package com.campus.lostfound.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
public class HomeController {

    @GetMapping("/api/health")
    public ResponseEntity<Map<String, Object>> root() {
        return ResponseEntity.ok(Map.of(
                "status", "UP",
                "service", "Campus Lost & Found Portal API",
                "frontendUrl", "http://localhost:5173",
                "endpoints", Map.of(
                        "items", "/api/items",
                        "users", "/api/users",
                        "h2Console", "/h2-console"
                )
        ));
    }
}

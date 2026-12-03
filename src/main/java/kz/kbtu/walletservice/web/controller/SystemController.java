package kz.kbtu.walletservice.web.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.Map;

@RestController
public class SystemController {

    @Tag(name = "System", description = "Service health")
    @Operation(summary = "Service status")
    @ApiResponse(responseCode = "200", description = "Service is up")
    @GetMapping("/api/v1/status")
    public Map<String, Object> getStatus() {
        return Map.of(
                "service", "wallet-service",
                "status", "UP",
                "timestamp", LocalDateTime.now()
        );
    }
}
package kz.kbtu.walletservice.app.config;

import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "api-info")
public record ApiInfoProperties(
        @NotBlank String title,
        @NotBlank String version,
        String description
) {}
package kz.kbtu.walletservice.app.config;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

@Validated
@ConfigurationProperties(prefix = "app.kafka")
public record KafkaTopicProperties(
        @NotBlank String transfersTopic,
        @NotBlank String transfersDltTopic,
        @NotBlank String notificationsGroup,
        @Positive int partitions,
        @PositiveOrZero int retryAttempts,
        @NotNull Duration retryInterval
) {}
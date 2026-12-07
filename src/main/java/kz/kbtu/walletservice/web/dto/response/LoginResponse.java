package kz.kbtu.walletservice.web.dto.response;

public record LoginResponse(
        String accessToken,
        String tokenType,
        long expiresIn
) {}

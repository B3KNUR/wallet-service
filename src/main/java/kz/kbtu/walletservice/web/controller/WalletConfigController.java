package kz.kbtu.walletservice.web.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import kz.kbtu.walletservice.app.config.WalletProperties;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/wallet/config")
public class WalletConfigController {

    private final WalletProperties walletProperties;

    public WalletConfigController(WalletProperties walletProperties) {
        this.walletProperties = walletProperties;
    }

    @Tag(name = "Configuration", description = "Current wallet settings")
    @Operation(summary = "Current wallet configuration", description = "Active currencies, transfer limit and commission settings from the active profile.")
    @ApiResponse(responseCode = "200", description = "Configuration")
    @GetMapping
    public WalletProperties getConfig() {
        return walletProperties;
    }
}

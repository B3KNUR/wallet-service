package kz.kbtu.walletservice.web.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import jakarta.validation.Valid;
import kz.kbtu.walletservice.web.dto.request.TransferRequest;
import kz.kbtu.walletservice.web.dto.response.TransferResponse;
import kz.kbtu.walletservice.web.mapper.WalletMapper;
import kz.kbtu.walletservice.domain.TransferResult;
import kz.kbtu.walletservice.app.WalletService;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/transfers")
public class TransferController {
    private final WalletService walletService;
    private final WalletMapper walletMapper;

    public TransferController(WalletService walletService, WalletMapper walletMapper) {
        this.walletService = walletService;
        this.walletMapper = walletMapper;
        System.out.println(walletService.getClass());
    }

    @Operation(summary = "Transfer money between wallets", description = "Both wallets must be ACTIVE and in the same currency. Commission is added to the debited amount. Amount must not exceed the transfer limit.")
    @ApiResponse(responseCode = "200", description = "Transfer completed")
    @ApiResponse(responseCode = "400", description = "Invalid request body", content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "One of the wallets not found", content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "Same wallet, limit exceeded, currency mismatch, wallet not active or insufficient funds", content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @PostMapping
    public TransferResponse transfer(@Valid @RequestBody TransferRequest request) {
        TransferResult result = walletService.transfer(
                request.fromWalletId(),
                request.toWalletId(),
                request.amount()
        );
        return walletMapper.toTransferResponse(result);
    }
}
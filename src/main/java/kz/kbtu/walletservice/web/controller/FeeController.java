package kz.kbtu.walletservice.web.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Positive;
import kz.kbtu.walletservice.web.dto.response.FeeResponse;
import kz.kbtu.walletservice.web.mapper.WalletMapper;
import kz.kbtu.walletservice.app.WalletService;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;

@RestController
@RequestMapping("/api/v1/fees")
public class FeeController {

    private final WalletService walletService;
    private final WalletMapper walletMapper;

    public FeeController(WalletService walletService, WalletMapper walletMapper) {
        this.walletService = walletService;
        this.walletMapper = walletMapper;
    }

    @Operation(summary = "Calculate transfer commission", description = "Shows the fee and the total amount for a given transfer amount.")
    @ApiResponse(responseCode = "200", description = "Fee calculated")
    @ApiResponse(responseCode = "400", description = "Amount is missing, not positive or has more than 2 decimals", content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @GetMapping
    public FeeResponse calculate(@RequestParam @Positive @Digits(integer = 15, fraction = 2) BigDecimal amount) {
        BigDecimal fee = walletService.calculateFee(amount);
        return walletMapper.toFeeResponse(amount, fee);
    }
}
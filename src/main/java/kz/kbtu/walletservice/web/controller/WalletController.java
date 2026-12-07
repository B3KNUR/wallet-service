package kz.kbtu.walletservice.web.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import kz.kbtu.walletservice.web.dto.request.AmountRequest;
import kz.kbtu.walletservice.web.dto.request.CreateWalletRequest;
import kz.kbtu.walletservice.web.dto.request.UpdateStatusRequest;
import kz.kbtu.walletservice.web.dto.response.ConversionResponse;
import kz.kbtu.walletservice.web.dto.response.PageResponse;
import kz.kbtu.walletservice.web.dto.response.WalletResponse;
import kz.kbtu.walletservice.web.mapper.WalletMapper;
import kz.kbtu.walletservice.domain.Wallet;
import kz.kbtu.walletservice.app.WalletService;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.util.UriComponentsBuilder;
import java.net.URI;

@Tag(name = "Wallets", description = "Create, read, change status and close wallets; deposits and withdrawals")
@RestController
@RequestMapping("/api/v1/wallets")
public class WalletController {
    private final WalletService walletService;
    private final WalletMapper walletMapper;

    public WalletController(WalletService walletService, WalletMapper walletMapper) {
        this.walletService = walletService;
        this.walletMapper = walletMapper;
    }

    @Operation(summary = "Create a wallet", description = "One open wallet per user and currency. Returns 201 with Location header.")
    @ApiResponse(responseCode = "201", description = "Wallet created")
    @ApiResponse(responseCode = "400", description = "Invalid request body", content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @PostMapping
    public ResponseEntity<WalletResponse> create(@Valid @RequestBody CreateWalletRequest request,
                                                 UriComponentsBuilder uriBuilder) {
        Wallet wallet = walletService.create(request.userId(), request.currency());

        URI location = uriBuilder
                .path("/api/v1/wallets/{id}")
                .buildAndExpand(wallet.getId())
                .toUri();

        return ResponseEntity.created(location).body(walletMapper.toWalletResponse(wallet));
    }


    @Operation(summary = "List wallets", description = "Paged list. Query params: page (from 0), size (default 20), sort (default id).")
    @ApiResponse(responseCode = "200", description = "Page of wallets")
    @GetMapping
    public PageResponse<WalletResponse> getAll(@PageableDefault(size = 20, sort = "id") Pageable pageable) {
        return walletMapper.toWalletPageResponse(walletService.getAll(pageable));
    }

    @Operation(summary = "Get a wallet by id", description = "Result is cached; the cache is cleared on any change of the wallet.")
    @ApiResponse(responseCode = "200", description = "Wallet found")
    @ApiResponse(responseCode = "400", description = "Id is not positive", content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Wallet not found", content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @GetMapping("/{id}")
    public WalletResponse getById(@PathVariable @Positive Long id) {
        return walletMapper.toWalletResponse(walletService.getById(id));
    }

    @Operation(summary = "Change wallet status", description = "ACTIVE or BLOCKED. A closed wallet cannot be changed; to close a wallet use DELETE.")
    @ApiResponse(responseCode = "200", description = "Status changed")
    @ApiResponse(responseCode = "400", description = "Invalid request body", content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Wallet not found", content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "Wallet is closed or status CLOSED requested", content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @PatchMapping("/{id}/status")
    public WalletResponse updateStatus(@PathVariable @Positive Long id,
                                       @Valid @RequestBody UpdateStatusRequest request) {
        Wallet wallet = walletService.updateStatus(id, request.status());
        return walletMapper.toWalletResponse(wallet);
    }

    @Operation(summary = "Close a wallet", description = "Balance must be 0. Closing an already closed wallet does nothing.")
    @ApiResponse(responseCode = "204", description = "Wallet closed")
    @ApiResponse(responseCode = "404", description = "Wallet not found", content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "Wallet balance is not zero", content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> close(@PathVariable @Positive Long id) {
        walletService.close(id);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Deposit money", description = "Wallet must be ACTIVE.")
    @ApiResponse(responseCode = "200", description = "Money deposited")
    @ApiResponse(responseCode = "400", description = "Invalid amount", content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Wallet not found", content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "Wallet is not active", content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @PostMapping("/{id}/deposits")
    public WalletResponse deposit(@PathVariable @Positive Long id,
                                  @Valid @RequestBody AmountRequest request) {
        Wallet wallet = walletService.deposit(id, request.amount());
        return walletMapper.toWalletResponse(wallet);
    }

    @Operation(summary = "Withdraw money", description = "Wallet must be ACTIVE and have enough money.")
    @ApiResponse(responseCode = "200", description = "Money withdrawn")
    @ApiResponse(responseCode = "400", description = "Invalid amount", content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Wallet not found", content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "Insufficient funds or wallet is not active", content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @PostMapping("/{id}/withdrawals")
    public WalletResponse withdraw(@PathVariable @Positive Long id,
                                   @Valid @RequestBody AmountRequest request) {
        Wallet wallet = walletService.withdraw(id, request.amount());
        return walletMapper.toWalletResponse(wallet);
    }

    @GetMapping("/{id}/converted")
    public ConversionResponse convert(@PathVariable @Positive Long id,
                                      @RequestParam @Pattern(regexp = "[A-Za-z]{3}",
                                              message = "{wallet.currency.pattern}") String to) {
        return walletMapper.toConversionResponse(walletService.convertBalance(id, to));
    }
}


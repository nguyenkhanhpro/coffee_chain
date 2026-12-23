package com.coffeechain.module.wallet.controller;

import com.coffeechain.middleware.AuthPrincipal;
import com.coffeechain.models.dto.requests.wallet.WalletTransactionSearchRequest;
import com.coffeechain.models.dto.responses.ApiResponse;
import com.coffeechain.models.dto.responses.wallet.WalletResponse;
import com.coffeechain.models.dto.responses.wallet.WalletTransactionResponse;
import com.coffeechain.module.wallet.services.WalletService;
import com.coffeechain.utils.ApiResponses;
import com.coffeechain.security.ManagerOrAbove;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.data.web.PagedModel;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class WalletController {

    private final WalletService walletService;
    private final ApiResponses responses;

    // So du vi cua toi (tao vi so du 0 neu khach chua co vi)
    @GetMapping("/me/wallet")
    public ApiResponse<WalletResponse> myWallet() {
        return responses.ok(walletService.getMyWallet(currentUserId()));
    }

    // Lich su giao dich: bo loc trong body, phan trang tren query (?page=0&size=20&sort=createdAt,desc)
    @PostMapping("/me/wallet/transactions/search")
    public ApiResponse<PagedModel<WalletTransactionResponse>> searchMyTransactions(
            @Valid @RequestBody WalletTransactionSearchRequest request,
            @PageableDefault(size = 20, sort = {"createdAt", "id"}, direction = Sort.Direction.DESC) Pageable pageable) {
        return responses.ok(new PagedModel<>(
                walletService.searchTransactions(currentUserId(), request, pageable)));
    }

    // Quan ly tro len xem vi khach de giai quyet khieu nai
    @GetMapping("/users/{userId}/wallet")
    @ManagerOrAbove
    public ApiResponse<WalletResponse> userWallet(@PathVariable Long userId) {
        return responses.ok(walletService.getWallet(userId));
    }

    /**
     * TODO: THAY bang cach lay user hien tai ma module dia chi giao hang (/api/me/addresses) dang dung.
     * Ban nay chi doc principal dang Long hoac chuoi so (id nguoi dung) tu SecurityContext.
     */
    private Long currentUserId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof AuthPrincipal p) {
            return p.id();
        }
        throw new IllegalStateException("Khong xac dinh duoc user hien tai tu SecurityContext");
    }
}
package com.rs.payments.wallet.service;

import java.util.UUID;
import com.rs.payments.wallet.model.Wallet;
import java.math.BigDecimal;
public interface WalletService {
    Wallet createWalletForUser(UUID userId);
    void deposit(UUID walletId, BigDecimal amount);

    void withdraw(UUID walletId, BigDecimal amount);

    void transfer(UUID fromWalletId, UUID toWalletId, BigDecimal amount);
    Wallet getWallet(UUID walletId);
}
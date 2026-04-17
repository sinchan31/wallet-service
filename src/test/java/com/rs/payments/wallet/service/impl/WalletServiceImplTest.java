package com.rs.payments.wallet.service.impl;

import com.rs.payments.wallet.exception.ResourceNotFoundException;
import com.rs.payments.wallet.model.Transaction;
import com.rs.payments.wallet.model.User;
import com.rs.payments.wallet.model.Wallet;
import com.rs.payments.wallet.repository.TransactionRepository;
import com.rs.payments.wallet.repository.UserRepository;
import com.rs.payments.wallet.repository.WalletRepository;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class WalletServiceImplTest {

    @Mock
    private TransactionRepository transactionRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private WalletRepository walletRepository;

    @InjectMocks
    private WalletServiceImpl walletService;

    // ✅ CREATE WALLET SUCCESS
    @Test
    @DisplayName("Should create wallet for existing user")
    void shouldCreateWalletForExistingUser() {

        UUID userId = UUID.randomUUID();
        User user = new User();
        user.setId(userId);

        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(userRepository.save(any(User.class))).thenReturn(user);

        Wallet result = walletService.createWalletForUser(userId);

        assertNotNull(result);
        assertEquals(BigDecimal.ZERO, result.getBalance());

        verify(userRepository).findById(userId);
        verify(userRepository).save(user);
    }

    // ❌ USER NOT FOUND
    @Test
    @DisplayName("Should throw exception when user not found")
    void shouldThrowExceptionWhenUserNotFound() {

        UUID userId = UUID.randomUUID();

        when(userRepository.findById(userId)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> walletService.createWalletForUser(userId));

        verify(userRepository, never()).save(any());
    }

    // ✅ DEPOSIT
    @Test
    void deposit_shouldIncreaseBalance() {

        UUID walletId = UUID.randomUUID();

        Wallet wallet = new Wallet();
        wallet.setBalance(BigDecimal.ZERO);

        when(walletRepository.findById(walletId)).thenReturn(Optional.of(wallet));

        walletService.deposit(walletId, new BigDecimal("100"));

        assertEquals(new BigDecimal("100"), wallet.getBalance());
        verify(transactionRepository).save(any(Transaction.class));
    }

    // ❌ NEGATIVE DEPOSIT
    @Test
    void deposit_shouldFail_whenAmountNegative() {

        UUID walletId = UUID.randomUUID();

        assertThrows(IllegalArgumentException.class,
                () -> walletService.deposit(walletId, new BigDecimal("-10")));
    }

    // ✅ WITHDRAW
    @Test
    void withdraw_shouldReduceBalance() {

        UUID walletId = UUID.randomUUID();

        Wallet wallet = new Wallet();
        wallet.setBalance(new BigDecimal("200"));

        when(walletRepository.findById(walletId)).thenReturn(Optional.of(wallet));

        walletService.withdraw(walletId, new BigDecimal("100"));

        assertEquals(new BigDecimal("100"), wallet.getBalance());
    }

    // ❌ INSUFFICIENT BALANCE
    @Test
    void withdraw_shouldFail_whenInsufficientBalance() {

        UUID walletId = UUID.randomUUID();

        Wallet wallet = new Wallet();
        wallet.setBalance(new BigDecimal("50"));

        when(walletRepository.findById(walletId)).thenReturn(Optional.of(wallet));

        assertThrows(IllegalArgumentException.class,
                () -> walletService.withdraw(walletId, new BigDecimal("100")));
    }

    // 🔥 TRANSFER
    @Test
    void transfer_shouldMoveMoneyBetweenWallets() {

        UUID fromId = UUID.randomUUID();
        UUID toId = UUID.randomUUID();

        Wallet fromWallet = new Wallet();
        fromWallet.setBalance(new BigDecimal("200"));

        Wallet toWallet = new Wallet();
        toWallet.setBalance(BigDecimal.ZERO);

        when(walletRepository.findById(fromId)).thenReturn(Optional.of(fromWallet));
        when(walletRepository.findById(toId)).thenReturn(Optional.of(toWallet));

        walletService.transfer(fromId, toId, new BigDecimal("100"));

        assertEquals(new BigDecimal("100"), fromWallet.getBalance());
        assertEquals(new BigDecimal("100"), toWallet.getBalance());

        verify(transactionRepository, times(2)).save(any(Transaction.class));
    }

    // ❌ SAME WALLET TRANSFER
    @Test
    void transfer_shouldFail_whenSameWallet() {

        UUID id = UUID.randomUUID();

        assertThrows(IllegalArgumentException.class,
                () -> walletService.transfer(id, id, new BigDecimal("100")));
    }
}
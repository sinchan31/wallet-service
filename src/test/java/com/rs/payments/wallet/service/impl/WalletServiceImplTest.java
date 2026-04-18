package com.rs.payments.wallet.service.impl;

import com.rs.payments.wallet.exception.ResourceNotFoundException;
import com.rs.payments.wallet.model.Transaction;
import com.rs.payments.wallet.model.TransactionType;
import com.rs.payments.wallet.model.User;
import com.rs.payments.wallet.model.Wallet;
import com.rs.payments.wallet.repository.TransactionRepository;
import com.rs.payments.wallet.repository.UserRepository;
import com.rs.payments.wallet.repository.WalletRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.ArgumentCaptor;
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
    private UserRepository userRepository;

    @Mock
    private WalletRepository walletRepository;

    @Mock
    private TransactionRepository transactionRepository;

    @InjectMocks
    private WalletServiceImpl walletService;

    private UUID userId;
    private UUID walletId;
    private User user;
    private Wallet wallet;

    @BeforeEach
    void setUp() {
        userId = UUID.randomUUID();
        walletId = UUID.randomUUID();

        user = new User();
        user.setId(userId);

        wallet = new Wallet();
        wallet.setId(walletId);
        wallet.setUser(user);
        wallet.setBalance(new BigDecimal("100.00"));
    }

    // ================= CREATE WALLET =================

    @Nested
    @DisplayName("createWalletForUser")
    class CreateWalletTests {

        @Test
        void shouldCreateWallet() {

            when(userRepository.findById(userId)).thenReturn(Optional.of(user));
            when(userRepository.save(any(User.class))).thenReturn(user);

            Wallet result = walletService.createWalletForUser(userId);

            assertNotNull(result);
            assertEquals(BigDecimal.ZERO, result.getBalance());

            verify(userRepository).save(user);
        }

        @Test
        void shouldThrow_whenUserNotFound() {

            when(userRepository.findById(userId)).thenReturn(Optional.empty());

            assertThrows(ResourceNotFoundException.class,
                    () -> walletService.createWalletForUser(userId));
        }
    }

    // ================= DEPOSIT =================

    @Nested
    @DisplayName("deposit")
    class DepositTests {

        @Test
        void shouldDepositSuccessfully() {

            when(walletRepository.findById(walletId)).thenReturn(Optional.of(wallet));

            walletService.deposit(walletId, new BigDecimal("50"));

            assertEquals(new BigDecimal("150.00"), wallet.getBalance());
            verify(transactionRepository).save(any(Transaction.class));
        }

        @Test
        void shouldFail_whenWalletNotFound() {

            when(walletRepository.findById(walletId)).thenReturn(Optional.empty());

            assertThrows(ResourceNotFoundException.class,
                    () -> walletService.deposit(walletId, new BigDecimal("50")));
        }

        @Test
        void shouldFail_whenAmountNegative() {

            assertThrows(IllegalArgumentException.class,
                    () -> walletService.deposit(walletId, new BigDecimal("-10")));
        }

        @Test
        void shouldFail_whenAmountZero() {

            assertThrows(IllegalArgumentException.class,
                    () -> walletService.deposit(walletId, BigDecimal.ZERO));
        }
    }

    // ================= WITHDRAW =================

    @Nested
    @DisplayName("withdraw")
    class WithdrawTests {

        @Test
        void shouldWithdrawSuccessfully() {

            when(walletRepository.findById(walletId)).thenReturn(Optional.of(wallet));

            walletService.withdraw(walletId, new BigDecimal("40"));

            assertEquals(new BigDecimal("60.00"), wallet.getBalance());
        }

        @Test
        void shouldFail_whenInsufficientBalance() {

            when(walletRepository.findById(walletId)).thenReturn(Optional.of(wallet));

            assertThrows(IllegalArgumentException.class,
                    () -> walletService.withdraw(walletId, new BigDecimal("200")));
        }

        @Test
        void shouldFail_whenAmountNegative() {

            assertThrows(IllegalArgumentException.class,
                    () -> walletService.withdraw(walletId, new BigDecimal("-10")));
        }
    }

    // ================= TRANSFER =================

    @Nested
    @DisplayName("transfer")
    class TransferTests {

        private UUID toWalletId;
        private Wallet toWallet;

        @BeforeEach
        void setupTransfer() {
            toWalletId = UUID.randomUUID();

            toWallet = new Wallet();
            toWallet.setId(toWalletId);
            toWallet.setBalance(new BigDecimal("50.00"));
        }

        @Test
        void shouldTransferSuccessfully() {

            when(walletRepository.findById(walletId)).thenReturn(Optional.of(wallet));
            when(walletRepository.findById(toWalletId)).thenReturn(Optional.of(toWallet));

            walletService.transfer(walletId, toWalletId, new BigDecimal("30"));

            assertEquals(new BigDecimal("70.00"), wallet.getBalance());
            assertEquals(new BigDecimal("80.00"), toWallet.getBalance());

            verify(transactionRepository, times(2)).save(any(Transaction.class));
        }

        @Test
        void shouldFail_whenSameWallet() {

            assertThrows(IllegalArgumentException.class,
                    () -> walletService.transfer(walletId, walletId, new BigDecimal("10")));
        }

        @Test
        void shouldFail_whenInsufficientBalance() {

            when(walletRepository.findById(walletId)).thenReturn(Optional.of(wallet));
            when(walletRepository.findById(toWalletId)).thenReturn(Optional.of(toWallet));

            assertThrows(IllegalArgumentException.class,
                    () -> walletService.transfer(walletId, toWalletId, new BigDecimal("1000")));
        }

        @Test
        void shouldFail_whenWalletNotFound() {

            when(walletRepository.findById(walletId)).thenReturn(Optional.empty());

            assertThrows(ResourceNotFoundException.class,
                    () -> walletService.transfer(walletId, toWalletId, new BigDecimal("10")));
        }
    }

    // ================= BALANCE =================

    @Nested
    @DisplayName("getWallet")
    class BalanceTests {

        @Test
        void shouldReturnWallet() {

            when(walletRepository.findById(walletId)).thenReturn(Optional.of(wallet));

            Wallet result = walletService.getWallet(walletId);

            assertEquals(new BigDecimal("100.00"), result.getBalance());
        }

        @Test
        void shouldFail_whenWalletNotFound() {

            when(walletRepository.findById(walletId)).thenReturn(Optional.empty());

            assertThrows(ResourceNotFoundException.class,
                    () -> walletService.getWallet(walletId));
        }
    }
}
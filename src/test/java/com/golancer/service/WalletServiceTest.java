package com.golancer.service;

import com.golancer.dao.WalletDao;
import com.golancer.data.model.Wallet;
import com.golancer.dto.wallet.MoneyTransferDto;
import com.golancer.exception.DatabaseException;
import com.golancer.exception.wallet.InsufficientBalanceException;
import com.golancer.exception.wallet.WalletAlreadyInUseException;
import com.golancer.exception.wallet.WalletNotFoundException;
import com.golancer.util.WalletUtils;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class WalletServiceTest {

	@Mock
	private WalletDao walletDao;

	@Mock
	private WalletUtils walletUtils;

	@InjectMocks
	private WalletService walletService;

	@Test
	void getWalletOrThrow_whenWalletExists_returnsWallet() throws SQLException {
		Wallet wallet = Wallet.builder().id(1L).userId(42L).balance(BigDecimal.valueOf(100)).build();

		when(walletDao.findOptionalByUserId(42L)).thenReturn(Optional.of(wallet));

		Wallet result = walletService.getWalletOrThrow(42L);

		assertThat(result.getId()).isEqualTo(1L);
		assertThat(result.getUserId()).isEqualTo(42L);
	}

	@Test
	void getWalletOrThrow_whenWalletNotFound_throwsWalletNotFoundException() throws SQLException {
		when(walletDao.findOptionalByUserId(42L)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> walletService.getWalletOrThrow(42L))
				.isInstanceOf(WalletNotFoundException.class);
	}

	@Test
	void getWalletOrThrow_whenDaoThrows_throwsDatabaseException() throws SQLException {
		when(walletDao.findOptionalByUserId(42L)).thenThrow(new SQLException("db error"));

		assertThatThrownBy(() -> walletService.getWalletOrThrow(42L))
				.isInstanceOf(DatabaseException.class);
	}

	@Test
	void getWalletByUserId_whenWalletExists_returnsOptionalWithWallet() throws SQLException {
		Wallet wallet = Wallet.builder().id(1L).userId(42L).build();

		when(walletDao.findOptionalByUserId(42L)).thenReturn(Optional.of(wallet));

		Optional<Wallet> result = walletService.getWalletByUserId(42L);

		assertThat(result).isPresent();
		assertThat(result.get().getId()).isEqualTo(1L);
	}

	@Test
	void getWalletByUserId_whenWalletNotFound_returnsEmptyOptional() throws SQLException {
		when(walletDao.findOptionalByUserId(42L)).thenReturn(Optional.empty());

		Optional<Wallet> result = walletService.getWalletByUserId(42L);

		assertThat(result).isEmpty();
	}

	@Test
	void getWalletByUserId_whenDaoThrows_throwsDatabaseException() throws SQLException {
		when(walletDao.findOptionalByUserId(42L)).thenThrow(new SQLException());

		assertThatThrownBy(() -> walletService.getWalletByUserId(42L))
				.isInstanceOf(DatabaseException.class);
	}

	@Test
	void linkWallet_whenWalletFree_linksSuccessfully() throws SQLException {
		Wallet wallet = Wallet.builder().id(1L).userId(null).cardNumber("9901000000000001").build();

		when(walletUtils.normalizeCardNumber("9901 0000 0000 0001")).thenReturn("9901000000000001");
		when(walletDao.findByCardNumber("9901000000000001")).thenReturn(wallet);

		walletService.linkWallet(42L, "9901 0000 0000 0001");

		verify(walletDao).update(argThat(w -> w.getUserId().equals(42L)));
	}

	@Test
	void linkWallet_whenWalletAlreadyInUse_throwsWalletAlreadyInUseException() throws SQLException {
		Wallet wallet = Wallet.builder().id(1L).userId(99L).cardNumber("9901000000000001").build();

		when(walletUtils.normalizeCardNumber("9901 0000 0000 0001")).thenReturn("9901000000000001");
		when(walletDao.findByCardNumber("9901000000000001")).thenReturn(wallet);

		assertThatThrownBy(() -> walletService.linkWallet(42L, "9901 0000 0000 0001"))
				.isInstanceOf(WalletAlreadyInUseException.class);
	}

	@Test
	void linkWallet_whenCardNotFound_throwsWalletNotFoundException() throws SQLException {
		when(walletUtils.normalizeCardNumber("9901 0000 0000 0001")).thenReturn("9901000000000001");
		when(walletDao.findByCardNumber("9901000000000001")).thenReturn(null);

		assertThatThrownBy(() -> walletService.linkWallet(42L, "9901 0000 0000 0001"))
				.isInstanceOf(WalletNotFoundException.class);
	}

	@Test
	void deposit_whenValidAmount_increasesBalance() throws SQLException {
		Wallet wallet = Wallet.builder().id(1L).userId(1L).balance(BigDecimal.valueOf(100)).build();

		walletService.deposit(wallet, BigDecimal.valueOf(50));

		assertThat(wallet.getBalance()).isEqualByComparingTo(BigDecimal.valueOf(150));
		verify(walletDao).update(wallet);
	}

	@Test
	void deposit_whenWalletIsNull_throwsWalletNotFoundException() {
		assertThatThrownBy(() -> walletService.deposit(null, BigDecimal.TEN))
				.isInstanceOf(WalletNotFoundException.class);
	}

	@Test
	void deposit_whenAmountIsZero_throwsInsufficientBalanceException() {
		Wallet wallet = Wallet.builder().id(1L).balance(BigDecimal.valueOf(100)).build();

		assertThatThrownBy(() -> walletService.deposit(wallet, BigDecimal.ZERO))
				.isInstanceOf(InsufficientBalanceException.class);
	}

	@Test
	void deposit_whenAmountIsNegative_throwsInsufficientBalanceException() {
		Wallet wallet = Wallet.builder().id(1L).balance(BigDecimal.valueOf(100)).build();

		assertThatThrownBy(() -> walletService.deposit(wallet, BigDecimal.valueOf(-10)))
				.isInstanceOf(InsufficientBalanceException.class);
	}

	@Test
	void depositByUserId_whenValid_increasesBalance() throws SQLException {
		Wallet wallet = Wallet.builder().id(1L).userId(1L).balance(BigDecimal.valueOf(100)).build();

		when(walletDao.findByUserIdForUpdate(1L)).thenReturn(wallet);

		walletService.depositByUserId(1L, BigDecimal.valueOf(50));

		assertThat(wallet.getBalance()).isEqualByComparingTo(BigDecimal.valueOf(150));
		verify(walletDao).update(wallet);
	}

	@Test
	void depositByUserId_whenDaoThrows_throwsDatabaseException() throws SQLException {
		when(walletDao.findByUserIdForUpdate(1L)).thenThrow(new SQLException());

		assertThatThrownBy(() -> walletService.depositByUserId(1L, BigDecimal.valueOf(50)))
				.isInstanceOf(DatabaseException.class);
	}

	@Test
	void withdraw_whenSufficientBalance_decreasesBalance() throws SQLException {
		Wallet wallet = Wallet.builder().id(1L).userId(1L).balance(BigDecimal.valueOf(100)).build();

		walletService.withdraw(wallet, BigDecimal.valueOf(40));

		assertThat(wallet.getBalance()).isEqualByComparingTo(BigDecimal.valueOf(60));
		verify(walletDao).update(wallet);
	}

	@Test
	void withdraw_whenWalletIsNull_throwsWalletNotFoundException() {
		assertThatThrownBy(() -> walletService.withdraw(null, BigDecimal.TEN))
				.isInstanceOf(WalletNotFoundException.class);
	}

	@Test
	void withdraw_whenInsufficientBalance_throwsInsufficientBalanceException() {
		Wallet wallet = Wallet.builder().id(1L).balance(BigDecimal.valueOf(5)).build();

		assertThatThrownBy(() -> walletService.withdraw(wallet, BigDecimal.TEN))
				.isInstanceOf(InsufficientBalanceException.class);
	}

	@Test
	void withdraw_whenAmountIsZero_throwsInsufficientBalanceException() {
		Wallet wallet = Wallet.builder().id(1L).balance(BigDecimal.valueOf(100)).build();

		assertThatThrownBy(() -> walletService.withdraw(wallet, BigDecimal.ZERO))
				.isInstanceOf(InsufficientBalanceException.class);
	}

	@Test
	void withdrawByUserId_whenValid_decreasesBalance() throws SQLException {
		Wallet wallet = Wallet.builder().id(1L).userId(1L).balance(BigDecimal.valueOf(100)).build();

		when(walletDao.findByUserIdForUpdate(1L)).thenReturn(wallet);

		walletService.withdrawByUserId(1L, BigDecimal.valueOf(40));

		assertThat(wallet.getBalance()).isEqualByComparingTo(BigDecimal.valueOf(60));
		verify(walletDao).update(wallet);
	}

	@Test
	void withdrawByUserId_whenInsufficientFunds_throwsInsufficientBalanceException() throws SQLException {
		Wallet wallet = Wallet.builder().id(1L).userId(1L).balance(BigDecimal.valueOf(5)).build();

		when(walletDao.findByUserIdForUpdate(1L)).thenReturn(wallet);

		assertThatThrownBy(() -> walletService.withdrawByUserId(1L, BigDecimal.valueOf(50)))
				.isInstanceOf(InsufficientBalanceException.class);
	}

	@Test
	void withdrawByUserId_whenDaoThrows_throwsDatabaseException() throws SQLException {
		when(walletDao.findByUserIdForUpdate(1L)).thenThrow(new SQLException());

		assertThatThrownBy(() -> walletService.withdrawByUserId(1L, BigDecimal.valueOf(50)))
				.isInstanceOf(DatabaseException.class);
	}

	@Test
	void transferMoney_whenSenderEqualsReceiver_throwsIllegalArgumentException() {
		assertThatThrownBy(() -> walletService.transferMoney(1L, 1L, BigDecimal.TEN))
				.isInstanceOf(IllegalArgumentException.class)
				.hasMessageContaining("yourself");
	}

	@Test
	void transferMoney_whenSenderIdLowerThanReceiverId_shouldWorkCorrectly() throws SQLException {
		Wallet sender = Wallet.builder().id(1L).userId(1L).balance(BigDecimal.valueOf(100)).build();
		Wallet receiver = Wallet.builder().id(2L).userId(2L).balance(BigDecimal.valueOf(100)).build();

		when(walletDao.findByUserIdForUpdate(1L)).thenReturn(sender);
		when(walletDao.findByUserIdForUpdate(2L)).thenReturn(receiver);

		walletService.transferMoney(1L, 2L, BigDecimal.TEN);

		assertThat(receiver.getBalance()).isEqualByComparingTo(BigDecimal.valueOf(110));
		assertThat(sender.getBalance()).isEqualByComparingTo(BigDecimal.valueOf(90));
	}

	@Test
	void transferMoney_whenSenderIdGreaterThanReceiverId_shouldWorkCorrectly() throws SQLException {
		Wallet sender = Wallet.builder().id(1L).userId(2L).balance(BigDecimal.valueOf(100)).build();
		Wallet receiver = Wallet.builder().id(2L).userId(1L).balance(BigDecimal.valueOf(100)).build();

		when(walletDao.findByUserIdForUpdate(1L)).thenReturn(sender);
		when(walletDao.findByUserIdForUpdate(2L)).thenReturn(receiver);

		walletService.transferMoney(1L, 2L, BigDecimal.TEN);

		assertThat(receiver.getBalance()).isEqualByComparingTo(BigDecimal.valueOf(110));
		assertThat(sender.getBalance()).isEqualByComparingTo(BigDecimal.valueOf(90));
	}

	@Test
	void transferMoney_whenThrowsInsufficientBalanceException() throws SQLException {
		Wallet sender   = Wallet.builder().id(1L).userId(1L).balance(BigDecimal.valueOf(5)).build();
		Wallet receiver = Wallet.builder().id(2L).userId(2L).balance(BigDecimal.valueOf(100)).build();

		when(walletDao.findByUserIdForUpdate(1L)).thenReturn(sender);
		when(walletDao.findByUserIdForUpdate(2L)).thenReturn(receiver);

		assertThatThrownBy(() -> walletService.transferMoney(1L, 2L, BigDecimal.TEN))
				.isInstanceOf(InsufficientBalanceException.class);
	}

	@Test
	void transferMoneyByDto_whenValid_resolvesIdsAndTransfers() throws SQLException {
		MoneyTransferDto dto = new MoneyTransferDto(
				"9901 0000 0000 0001",
				"9901 0000 0000 0002",
				BigDecimal.TEN
		);

		Wallet sender   = Wallet.builder().id(1L).userId(1L).balance(BigDecimal.valueOf(100)).build();
		Wallet receiver = Wallet.builder().id(2L).userId(2L).balance(BigDecimal.valueOf(50)).build();

		when(walletUtils.normalizeCardNumber("9901 0000 0000 0001")).thenReturn("9901000000000001");
		when(walletUtils.normalizeCardNumber("9901 0000 0000 0002")).thenReturn("9901000000000002");
		when(walletDao.findUserIdByCard("9901000000000001")).thenReturn(1L);
		when(walletDao.findUserIdByCard("9901000000000002")).thenReturn(2L);
		when(walletDao.findByUserIdForUpdate(1L)).thenReturn(sender);
		when(walletDao.findByUserIdForUpdate(2L)).thenReturn(receiver);

		walletService.transferMoney(dto);

		assertThat(sender.getBalance()).isEqualByComparingTo(BigDecimal.valueOf(90));
		assertThat(receiver.getBalance()).isEqualByComparingTo(BigDecimal.valueOf(60));
	}

	@Test
	void transferMoneyByDto_whenDaoThrows_throwsDatabaseException() throws SQLException {
		MoneyTransferDto dto = new MoneyTransferDto(
				"9901 0000 0000 0001",
				"9901 0000 0000 0002",
				BigDecimal.TEN
		);

		when(walletUtils.normalizeCardNumber(any())).thenReturn("9901000000000001");
		when(walletDao.findUserIdByCard(any())).thenThrow(new SQLException());

		assertThatThrownBy(() -> walletService.transferMoney(dto))
				.isInstanceOf(DatabaseException.class);
	}

	@Test
	void transferMoney_whenValid_transfersCorrectly() throws SQLException {
		Wallet sender   = Wallet.builder().id(1L).userId(1L).balance(BigDecimal.valueOf(100)).build();
		Wallet receiver = Wallet.builder().id(2L).userId(2L).balance(BigDecimal.valueOf(50)).build();

		when(walletDao.findByUserIdForUpdate(1L)).thenReturn(sender);
		when(walletDao.findByUserIdForUpdate(2L)).thenReturn(receiver);

		walletService.transferMoney(1L, 2L, BigDecimal.TEN);

		assertThat(sender.getBalance()).isEqualByComparingTo(BigDecimal.valueOf(90));
		assertThat(receiver.getBalance()).isEqualByComparingTo(BigDecimal.valueOf(60));
	}

	@Test
	void transferMoney_whenDaoThrows_throwsDatabaseException() throws SQLException {
		when(walletDao.findByUserIdForUpdate(anyLong())).thenThrow(new SQLException());

		assertThatThrownBy(() -> walletService.transferMoney(1L, 2L, BigDecimal.TEN))
				.isInstanceOf(DatabaseException.class);
	}

	@Test
	void assignWalletToUser_whenValid_setsUserIdAndUpdates() throws SQLException {
		Wallet wallet = Wallet.builder().id(1L).userId(null).build();

		walletService.assignWalletToUser(wallet, 42L);

		assertThat(wallet.getUserId()).isEqualTo(42L);
		verify(walletDao).update(wallet);
	}

	@Test
	void assignWalletToUser_whenNullUserId_unlinksWallet() throws SQLException {
		Wallet wallet = Wallet.builder().id(1L).userId(42L).build();

		walletService.assignWalletToUser(wallet, null);

		assertThat(wallet.getUserId()).isNull();
		verify(walletDao).update(wallet);
	}

	@Test
	void updateWallet_whenValid_callsDaoUpdate() throws SQLException {
		Wallet wallet = Wallet.builder().id(1L).userId(1L).balance(BigDecimal.valueOf(100)).build();

		walletService.updateWallet(wallet);

		verify(walletDao).update(wallet);
	}

	@Test
	void updateWallet_whenDaoThrows_throwsDatabaseException() throws SQLException {
		Wallet wallet = Wallet.builder().id(1L).build();

		doThrow(new SQLException()).when(walletDao).update(wallet);

		assertThatThrownBy(() -> walletService.updateWallet(wallet))
				.isInstanceOf(DatabaseException.class);
	}

	@Test
	void createWallet_whenValid_savesWalletWithCorrectCardNumber() throws SQLException {
		when(walletDao.generateNextCardNumber()).thenReturn(1L);

		walletService.createWallet(42L);

		verify(walletDao).save(argThat(w ->
				w.getUserId().equals(42L) &&
						w.getCardNumber().equals("9901000000000001") &&
						w.getBalance().compareTo(BigDecimal.ZERO) == 0
		));
	}

	@Test
	void createWallet_whenDaoThrowsOnGenerate_throwsDatabaseException() throws SQLException {
		when(walletDao.generateNextCardNumber()).thenThrow(new SQLException());

		assertThatThrownBy(() -> walletService.createWallet(42L))
				.isInstanceOf(DatabaseException.class);
	}

	@Test
	void createWallet_whenDaoThrowsOnSave_throwsDatabaseException() throws SQLException {
		when(walletDao.generateNextCardNumber()).thenReturn(1L);
		when(walletDao.save(any())).thenThrow(new SQLException());

		assertThatThrownBy(() -> walletService.createWallet(42L))
				.isInstanceOf(DatabaseException.class);
	}

}
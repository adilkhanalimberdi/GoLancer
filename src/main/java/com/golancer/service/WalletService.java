package com.golancer.service;

import com.golancer.dao.WalletDao;
import com.golancer.data.model.Wallet;
import com.golancer.dto.wallet.MoneyTransferDto;
import com.golancer.exception.DatabaseException;
import com.golancer.exception.wallet.InsufficientBalanceException;
import com.golancer.exception.wallet.WalletAlreadyInUseException;
import com.golancer.exception.wallet.WalletNotFoundException;
import com.golancer.util.WalletUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class WalletService {

	private final WalletDao walletDao;
	private final WalletUtils walletUtils;

	private Wallet getByCardNumber(String cardNumber) {
		try {
			return Optional.ofNullable(walletDao.findByCardNumber(walletUtils.normalizeCardNumber(cardNumber)))
					.orElseThrow(() -> new WalletNotFoundException("Wallet not found"));
		} catch (SQLException ex) {
			throw new DatabaseException("Failed to fetch wallet", ex);
		}
	}

	public Wallet getWalletOrThrow(Long userId) {
		return getWalletByUserId(userId)
				.orElseThrow(() -> new WalletNotFoundException("Wallet not found"));
	}

	public Optional<Wallet> getWalletByUserId(Long userId) {
		try {
			return walletDao.findOptionalByUserId(userId);
		} catch (SQLException ex) {
			throw new DatabaseException("Failed to fetch wallet by user id: " + userId, ex);
		}
	}

	@Transactional(rollbackFor = Exception.class)
	public void linkWallet(Long userId, String cardNumber) {
		Wallet wallet = getByCardNumber(cardNumber);

		if (wallet.getUserId() != null) {
			throw new WalletAlreadyInUseException("This wallet is already in use");
		}

		wallet.setUserId(userId);

		try {
			walletDao.update(wallet);
		} catch (SQLException ex) {
			throw new DatabaseException("Failed to update wallet", ex);
		}
	}

	protected void deposit(Wallet wallet, BigDecimal amount) {
		if (wallet == null) {
			throw new WalletNotFoundException("Wallet not found");
		}

		if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
			throw new InsufficientBalanceException("Amount must be positive");
		}

		wallet.setBalance(wallet.getBalance().add(amount));
		updateWallet(wallet);
	}

	@Transactional(rollbackFor = Exception.class)
	public void depositByUserId(Long userId, BigDecimal amount) {
		Wallet wallet;

		try {
			wallet = walletDao.findByUserIdForUpdate(userId);
		} catch (SQLException ex) {
			throw new DatabaseException("Failed to fetch wallet", ex);
		}

		deposit(wallet, amount);
	}

	protected void withdraw(Wallet wallet, BigDecimal amount) {
		if (wallet == null) {
			throw new WalletNotFoundException("Wallet not found");
		}

		if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
			throw new InsufficientBalanceException("Amount must be positive");
		}

		if (wallet.getBalance().compareTo(amount) < 0) {
			throw new InsufficientBalanceException("Not enough money on wallet");
		}

		wallet.setBalance(wallet.getBalance().subtract(amount));
		updateWallet(wallet);
	}

	@Transactional(rollbackFor = Exception.class)
	public void withdrawByUserId(Long userId, BigDecimal amount) {
		Wallet wallet;

		try {
			wallet = walletDao.findByUserIdForUpdate(userId);
		} catch (SQLException ex) {
			throw new DatabaseException("Failed to fetch wallet", ex);
		}

		withdraw(wallet, amount);
	}

	@Transactional(rollbackFor = Exception.class)
	public void transferMoney(MoneyTransferDto dto) {
		try {
			Long senderId = walletDao.findUserIdByCard(walletUtils.normalizeCardNumber(dto.senderCardNumber()));
			Long receiverId = walletDao.findUserIdByCard(walletUtils.normalizeCardNumber(dto.receiverCardNumber()));

			transferMoney(senderId, receiverId, dto.amount());
		} catch (SQLException ex) {
			throw new DatabaseException("Failed to fetch wallet", ex);
		}
	}

	@Transactional(rollbackFor = Exception.class)
	public void transferMoney(Long senderId, Long receiverId, BigDecimal amount) {
		if (senderId.equals(receiverId)) {
			throw new IllegalArgumentException("Cannot transfer money to yourself");
		}

		try {
			boolean senderFirst = senderId < receiverId;

			Wallet firstLock  = walletDao.findByUserIdForUpdate(senderFirst ? senderId : receiverId);
			Wallet secondLock = walletDao.findByUserIdForUpdate(senderFirst ? receiverId : senderId);

			Wallet sender   = senderFirst ? firstLock : secondLock;
			Wallet receiver = senderFirst ? secondLock : firstLock;

			withdraw(sender, amount);
			deposit(receiver, amount);
		} catch (SQLException ex) {
			throw new DatabaseException("Failed to fetch wallet", ex);
		}
	}

	public void assignWalletToUser(Wallet wallet, Long userId) {
		wallet.setUserId(userId);
		updateWallet(wallet);
	}

	@Transactional(rollbackFor = Exception.class)
	public void createWallet(Long userId) {
		Long walletCardNumberSuffix;

		try {
			walletCardNumberSuffix = walletDao.generateNextCardNumber();
		} catch (SQLException ex) {
			throw new DatabaseException("Failed to fetch wallet card number suffix", ex);
		}

		String cardNumber = String.format("9901%012d", walletCardNumberSuffix);

		Wallet wallet = Wallet.builder()
				.userId(userId)
				.cardNumber(cardNumber)
				.balance(BigDecimal.ZERO)
				.build();

		try {
			walletDao.save(wallet);
		} catch (SQLException ex) {
			throw new DatabaseException("Failed to create wallet", ex);
		}
	}

	public void updateWallet(Wallet wallet) {
		try {
			walletDao.update(wallet);
		} catch (SQLException ex) {
			throw new DatabaseException("Failed to update wallet", ex);
		}
	}

}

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
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.Optional;

/**
 * Service class responsible for managing user wallets, financial transactions,
 * deposits, withdrawals, and inner-system money transfers.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class WalletService {

	private final WalletDao walletDao;
	private final WalletUtils walletUtils;

	private Wallet getByCardNumber(String cardNumber) {
		Wallet wallet;

		try {
			wallet = walletDao.findByCardNumber(walletUtils.normalizeCardNumber(cardNumber));
		} catch (SQLException ex) {
			log.error("Database error while fetching wallet by card number", ex);
			throw new DatabaseException("Failed to fetch wallet", ex);
		}

		if (wallet == null) {
			throw new WalletNotFoundException("Wallet not found");
		}

		return wallet;
	}

	/**
	 * Retrieves a wallet by the user ID or throws an exception if not found.
	 *
	 * @param userId the ID of the user whose wallet is requested
	 * @return the found {@link Wallet}
	 * @throws WalletNotFoundException if the wallet does not exist for the given user
	 */
	public Wallet getWalletOrThrow(Long userId) {
		return getWalletByUserId(userId)
				.orElseThrow(() -> {
					log.warn("Wallet search failed: no wallet found for user Id: {}", userId);
					return new WalletNotFoundException("Wallet not found");
				});
	}

	/**
	 * Safely retrieves an optional wallet linked to the specified user ID.
	 *
	 * @param userId the ID of the user
	 * @return an {@link Optional} containing the wallet, or empty if none found
	 * @throws DatabaseException if a database access error occurs
	 */
	public Optional<Wallet> getWalletByUserId(Long userId) {
		try {
			return walletDao.findOptionalByUserId(userId);
		} catch (SQLException ex) {
			log.error("Database error while fetching wallet for user Id: {}", userId, ex);
			throw new DatabaseException("Failed to fetch wallet by user id: " + userId, ex);
		}
	}

	/**
	 * Links an existing unassigned wallet card to a specific user.
	 *
	 * @param userId     the ID of the user to link the wallet to
	 * @param cardNumber the card number to be linked
	 * @throws WalletNotFoundException     if no wallet exists with the given card number
	 * @throws WalletAlreadyInUseException if the wallet card is already assigned to another user
	 * @throws DatabaseException           if a database access error occurs
	 */
	@Transactional(rollbackFor = Exception.class)
	public void linkWallet(Long userId, String cardNumber) {
		Wallet wallet = getByCardNumber(cardNumber);

		if (wallet.getUserId() != null) {
			log.warn("Link wallet failed: card number ****{} is already owned by user Id: {}",
					cardNumber.substring(Math.max(0, cardNumber.length() - 4)), wallet.getUserId());
			throw new WalletAlreadyInUseException("This wallet is already in use");
		}

		wallet.setUserId(userId);

		try {
			walletDao.update(wallet);
			log.info("Successfully linked card number to user Id: {}", userId);
		} catch (SQLException ex) {
			log.error("Database error while updating wallet during linking process", ex);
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

	/**
	 * Deposits a specified amount of money into the user's wallet with pessimistic locking.
	 *
	 * @param userId the ID of the user
	 * @param amount the money amount to deposit
	 * @throws DatabaseException if a database access error occurs
	 */
	@Transactional(rollbackFor = Exception.class)
	public void depositByUserId(Long userId, BigDecimal amount) {
		log.info("Initiating deposit of {} for user Id: {}", amount, userId);
		Wallet wallet;

		try {
			wallet = walletDao.findByUserIdForUpdate(userId);
		} catch (SQLException ex) {
			log.error("Database error while acquiring wallet lock for deposit, user Id: {}", userId, ex);
			throw new DatabaseException("Failed to fetch wallet", ex);
		}

		deposit(wallet, amount);
		log.info("Successfully deposited {} to user Id: {}", amount, userId);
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

	/**
	 * Withdraws a specified amount of money from the user's wallet with pessimistic locking.
	 *
	 * @param userId the ID of the user
	 * @param amount the money amount to withdraw
	 * @throws DatabaseException if a database access error occurs
	 */
	@Transactional(rollbackFor = Exception.class)
	public void withdrawByUserId(Long userId, BigDecimal amount) {
		log.info("Initiating withdrawal of {} for user Id: {}", amount, userId);
		Wallet wallet;

		try {
			wallet = walletDao.findByUserIdForUpdate(userId);
		} catch (SQLException ex) {
			log.error("Database error while acquiring wallet lock for withdrawal, user Id: {}", userId, ex);
			throw new DatabaseException("Failed to fetch wallet", ex);
		}

		withdraw(wallet, amount);
		log.info("Successfully withdrew {} from user Id: {}", amount, userId);
	}

	/**
	 * Performs a money transfer between two wallets using card numbers provided in DTO.
	 *
	 * @param dto data transfer object containing sender card, receiver card, and transfer amount
	 * @throws DatabaseException if database operations fail
	 */
	@Transactional(rollbackFor = Exception.class)
	public void transferMoney(MoneyTransferDto dto) {
		try {
			Long senderId = walletDao.findUserIdByCard(walletUtils.normalizeCardNumber(dto.senderCardNumber()));
			Long receiverId = walletDao.findUserIdByCard(walletUtils.normalizeCardNumber(dto.receiverCardNumber()));

			transferMoney(senderId, receiverId, dto.amount());
		} catch (SQLException ex) {
			log.error("Database error during card-to-id transfer translation", ex);
			throw new DatabaseException("Failed to fetch wallet", ex);
		}
	}

	/**
	 * Transfers funds between users utilizing strict locking order based on ID scale to prevent deadlocks.
	 *
	 * @param senderId   the ID of the fund sender
	 * @param receiverId the ID of the fund receiver
	 * @param amount     the transfer amount
	 * @throws IllegalArgumentException if sender tries to transfer money to themselves
	 * @throws DatabaseException        if database locking fails
	 */
	@Transactional(rollbackFor = Exception.class)
	public void transferMoney(Long senderId, Long receiverId, BigDecimal amount) {
		if (senderId.equals(receiverId)) {
			log.warn("Transfer rejected: User {} tried to send money to themselves", senderId);
			throw new IllegalArgumentException("Cannot transfer money to yourself");
		}

		log.info("Executing transaction: Transfer {} from user {} to user {}", amount, senderId, receiverId);

		try {
			boolean senderFirst = senderId < receiverId;

			Wallet firstLock  = walletDao.findByUserIdForUpdate(senderFirst ? senderId : receiverId);
			Wallet secondLock = walletDao.findByUserIdForUpdate(senderFirst ? receiverId : senderId);

			Wallet sender   = senderFirst ? firstLock : secondLock;
			Wallet receiver = senderFirst ? secondLock : firstLock;

			withdraw(sender, amount);
			deposit(receiver, amount);

			log.info("Transaction successful: {} transferred from {} to {}", amount, senderId, receiverId);
		} catch (SQLException ex) {
			log.error("Database error during deadlock-preventing money transfer structure", ex);
			throw new DatabaseException("Failed to fetch wallet", ex);
		}
	}

	/**
	 * Mandatorily assigns an active wallet to a specific user.
	 *
	 * @param wallet the wallet entity
	 * @param userId the user ID to assign
	 */
	public void assignWalletToUser(Wallet wallet, Long userId) {
		wallet.setUserId(userId);
		updateWallet(wallet);
	}

	/**
	 * Generates and registers a new secure system wallet card for the specified user.
	 *
	 * @param userId the ID of the user who will own the generated wallet
	 * @throws DatabaseException if card number sequence generation or storage fails
	 */
	@Transactional(rollbackFor = Exception.class)
	public void createWallet(Long userId) {
		Long walletCardNumberSuffix;

		try {
			walletCardNumberSuffix = walletDao.generateNextCardNumber();
		} catch (SQLException ex) {
			log.error("Database error while fetching next card sequence number for user Id: {}", userId, ex);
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
			log.info("Created new system wallet card ****{} for user Id: {}", cardNumber.substring(12), userId);
		} catch (SQLException ex) {
			log.error("Database error during new wallet entity insertion for user Id: {}", userId, ex);
			throw new DatabaseException("Failed to create wallet", ex);
		}
	}

	/**
	 * Direct database synchronization for updated wallet states.
	 *
	 * @param wallet the modified wallet entity
	 * @throws DatabaseException if update statement execution fails
	 */
	public void updateWallet(Wallet wallet) {
		try {
			walletDao.update(wallet);
		} catch (SQLException ex) {
			log.error("Database error during synchronized wallet update for wallet Id: {}", wallet.getId(), ex);
			throw new DatabaseException("Failed to update wallet", ex);
		}
	}

}

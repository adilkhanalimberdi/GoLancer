package com.golancer.dao;

import com.golancer.data.enums.Language;
import com.golancer.data.enums.UserRole;
import com.golancer.data.model.User;
import com.golancer.data.model.Wallet;
import com.golancer.exception.wallet.WalletHasNoUserException;
import com.golancer.mapper.UserMapper;
import com.golancer.mapper.WalletMapper;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("WalletDao tests")
class WalletDaoTest extends BaseDaoTest {

	static WalletDao walletDao;
	static UserDao userDao;

	@BeforeAll
	static void setUp() {
		walletDao = new WalletDao(dataSource, new WalletMapper());
		userDao = new UserDao(dataSource, new UserMapper());
	}

	private Long insertUser() throws SQLException {
		User user = User.builder()
				.name("Test User")
				.email("test@test.com")
				.password("password")
				.role(UserRole.CLIENT)
				.preferredLanguage(Language.EN)
				.isActive(true)
				.build();

		User created = userDao.save(user);
		return created.getId();
	}

	private Long insertSecondUser() throws SQLException {
		User user = User.builder()
				.name("Second User")
				.email("second@test.com")
				.password("password")
				.role(UserRole.FREELANCER)
				.preferredLanguage(Language.EN)
				.isActive(true)
				.build();

		User created = userDao.save(user);
		return created.getId();
	}

	private Wallet saveWallet(Long userId, String cardNumber, BigDecimal balance) throws SQLException {
		Wallet wallet = Wallet.builder()
				.userId(userId)
				.cardNumber(cardNumber)
				.balance(balance)
				.build();

		return walletDao.save(wallet);
	}

	@Test
	void findUserIdByCard_shouldReturnUserId_whenCardExists() throws SQLException {
		Long userId = insertUser();
		saveWallet(userId, "1234567890123456", BigDecimal.valueOf(100));

		Long result = walletDao.findUserIdByCard("1234567890123456");

		assertThat(result).isEqualTo(userId);
	}

	@Test
	void findUserIdByCard_shouldThrow_whenCardNotFound() {
		assertThatThrownBy(() -> walletDao.findUserIdByCard("0000000000000000"))
				.isInstanceOf(WalletHasNoUserException.class)
				.hasMessageContaining("Wallet has no user");
	}

	@Test
	void generateNextCardNumber_shouldReturnPositiveNumber() throws SQLException {
		Long cardNumber = walletDao.generateNextCardNumber();

		assertThat(cardNumber).isPositive();
	}

	@Test
	void generateNextCardNumber_shouldReturnUniqueValues() throws SQLException {
		Long first = walletDao.generateNextCardNumber();
		Long second = walletDao.generateNextCardNumber();

		assertThat(first).isNotEqualTo(second);
	}

	@Test
	void findByUserId_shouldReturnWallet_whenUserExists() throws SQLException {
		Long userId = insertUser();
		saveWallet(userId, "1234567890123456", BigDecimal.valueOf(500));

		Wallet result = walletDao.findByUserId(userId);

		assertThat(result).isNotNull();
		assertThat(result.getUserId()).isEqualTo(userId);
		assertThat(result.getCardNumber()).isEqualTo("1234567890123456");
		assertThat(result.getBalance()).isEqualByComparingTo(BigDecimal.valueOf(500));
	}

	@Test
	void findByUserId_shouldReturnNull_whenWalletNotFound() throws SQLException {
		Wallet result = walletDao.findByUserId(999L);

		assertThat(result).isNull();
	}

	@Test
	void findOptionalByUserId_shouldReturnNonEmptyOptional_whenWalletExists() throws SQLException {
		Long userId = insertUser();
		saveWallet(userId, "1234567890123456", BigDecimal.valueOf(200));

		Optional<Wallet> result = walletDao.findOptionalByUserId(userId);

		assertThat(result).isPresent();
		assertThat(result.get().getUserId()).isEqualTo(userId);
	}

	@Test
	void findOptionalByUserId_shouldReturnEmptyOptional_whenWalletNotExists() throws SQLException {
		Optional<Wallet> result = walletDao.findOptionalByUserId(999L);

		assertThat(result).isEmpty();
	}

	@Test
	void findByUserIdForUpdate_shouldReturnWallet_whenExists() throws SQLException {
		Long userId = insertUser();
		saveWallet(userId, "1234567890123456", BigDecimal.valueOf(300));

		Wallet result = walletDao.findByUserIdForUpdate(userId);

		assertThat(result).isNotNull();
		assertThat(result.getUserId()).isEqualTo(userId);
		assertThat(result.getBalance()).isEqualByComparingTo(BigDecimal.valueOf(300));
	}

	@Test
	void findByUserIdForUpdate_shouldReturnNull_whenNotFound() throws SQLException {
		Wallet result = walletDao.findByUserIdForUpdate(999L);

		assertThat(result).isNull();
	}

	@Test
	void findByCardNumber_shouldReturnWallet_whenCardExists() throws SQLException {
		Long userId = insertUser();
		saveWallet(userId, "1234567890123456", BigDecimal.valueOf(750));

		Wallet result = walletDao.findByCardNumber("1234567890123456");

		assertThat(result).isNotNull();
		assertThat(result.getCardNumber()).isEqualTo("1234567890123456");
		assertThat(result.getUserId()).isEqualTo(userId);
	}

	@Test
	void findByCardNumber_shouldReturnNull_whenCardNotFound() throws SQLException {
		Wallet result = walletDao.findByCardNumber("0000000000000000");

		assertThat(result).isNull();
	}

	@Test
	void save_shouldPersistWallet_andReturnWithId() throws SQLException {
		Long userId = insertUser();
		Wallet wallet = Wallet.builder()
				.userId(userId)
				.cardNumber("9876543210987654")
				.balance(BigDecimal.valueOf(1000))
				.build();

		Wallet saved = walletDao.save(wallet);

		assertThat(saved.getId()).isNotNull().isPositive();
		assertThat(saved.getCardNumber()).isEqualTo("9876543210987654");
		assertThat(saved.getBalance()).isEqualByComparingTo(BigDecimal.valueOf(1000));
	}

	@Test
	void save_shouldBeRetrievable_afterSave() throws SQLException {
		Long userId = insertUser();
		Wallet wallet = Wallet.builder()
				.userId(userId)
				.cardNumber("9876543210987654")
				.balance(BigDecimal.valueOf(1000))
				.build();

		walletDao.save(wallet);
		Wallet found = walletDao.findByUserId(userId);

		assertThat(found).isNotNull();
		assertThat(found.getCardNumber()).isEqualTo("9876543210987654");
	}

	@Test
	void save_shouldAllowNullUserId() throws SQLException {
		Wallet wallet = Wallet.builder()
				.userId(null)
				.cardNumber("1111222233334444")
				.balance(BigDecimal.ZERO)
				.build();

		Wallet saved = walletDao.save(wallet);

		assertThat(saved.getId()).isNotNull().isPositive();
		assertThat(saved.getUserId()).isNull();
	}

	@Test
	void update_shouldUpdateBalance() throws SQLException {
		Long userId = insertUser();
		Wallet wallet = saveWallet(userId, "1234567890123456", BigDecimal.valueOf(100));

		wallet.setBalance(BigDecimal.valueOf(999));
		walletDao.update(wallet);

		Wallet updated = walletDao.findByUserId(userId);
		assertThat(updated.getBalance()).isEqualByComparingTo(BigDecimal.valueOf(999));
	}

	@Test
	void update_shouldUpdateCardNumber() throws SQLException {
		Long userId = insertUser();
		Wallet wallet = saveWallet(userId, "1234567890123456", BigDecimal.valueOf(100));

		wallet.setCardNumber("9999888877776666");
		walletDao.update(wallet);

		Wallet updated = walletDao.findByCardNumber("9999888877776666");
		assertThat(updated).isNotNull();
		assertThat(updated.getId()).isEqualTo(wallet.getId());
	}

	@Test
	void update_shouldUpdateUserId() throws SQLException {
		Long firstUserId = insertUser();
		Long secondUserId = insertSecondUser();
		Wallet wallet = saveWallet(firstUserId, "1234567890123456", BigDecimal.valueOf(100));

		wallet.setUserId(secondUserId);
		walletDao.update(wallet);

		Wallet updated = walletDao.findByUserId(secondUserId);
		assertThat(updated).isNotNull();
		assertThat(updated.getId()).isEqualTo(wallet.getId());
	}
}
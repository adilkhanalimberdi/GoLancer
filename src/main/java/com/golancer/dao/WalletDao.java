package com.golancer.dao;

import com.golancer.data.model.Wallet;
import com.golancer.exception.wallet.WalletCardNumberGenerateException;
import com.golancer.exception.wallet.WalletCreationException;
import com.golancer.exception.wallet.WalletHasNoUserException;
import com.golancer.exception.wallet.WalletUpdateException;
import com.golancer.mapper.WalletMapper;
import org.springframework.stereotype.Repository;

import javax.sql.DataSource;
import java.sql.*;
import java.util.Optional;

@Repository
public class WalletDao extends BaseDao {

	private final WalletMapper walletMapper;

	public WalletDao(DataSource dataSource, WalletMapper walletMapper) {
		super(dataSource);
		this.walletMapper = walletMapper;
	}

	public Long findUserIdByCard(String cardNumber) throws SQLException {
		String query = "select user_id from wallets where card_number = ?";

		Connection connection = getConnection();
		try (PreparedStatement statement = connection.prepareStatement(query)) {
			statement.setString(1, cardNumber);

			try (ResultSet resultSet = statement.executeQuery()) {
				if (resultSet.next()) {
					return resultSet.getLong(1);
				} else {
					throw new WalletHasNoUserException("Wallet has no user");
				}
			}
		} finally {
			releaseConnection(connection);
		}
	}

	public Long generateNextCardNumber() throws SQLException {
		String query = "select nextval('wallet_card_number_seq')";

		Connection connection = getConnection();
		try (Statement statement = connection.createStatement();
			 ResultSet resultSet = statement.executeQuery(query)) {
			if (resultSet.next()) {
				return resultSet.getLong(1);
			} else {
				throw new WalletCardNumberGenerateException("failed to generate card number");
			}
		} finally {
			releaseConnection(connection);
		}
	}

	public Optional<Wallet> findOptionalByUserId(Long userId) throws SQLException {
		return Optional.ofNullable(findByUserId(userId));
	}

	public Wallet findByUserId(Long userId) throws SQLException {
		Wallet wallet = null;
		String query = "select * from wallets where user_id = ?";

		Connection connection = getConnection();
		try (PreparedStatement statement = connection.prepareStatement(query)) {
			statement.setLong(1, userId);

			try (ResultSet resultSet = statement.executeQuery()) {
				if (resultSet.next()) {
					wallet = walletMapper.toEntity(resultSet);
				}
			}
		} finally {
			releaseConnection(connection);
		}

		return wallet;
	}

	public Wallet findByUserIdForUpdate(Long userId) throws SQLException {
		Wallet wallet = null;
		String query = "select * from wallets where user_id = ? for update";

		Connection connection = getConnection();
		try (PreparedStatement statement = connection.prepareStatement(query)) {
			statement.setLong(1, userId);

			try (ResultSet resultSet = statement.executeQuery()) {
				if (resultSet.next()) {
					wallet = walletMapper.toEntity(resultSet);
				}
			}
		} finally {
			releaseConnection(connection);
		}

		return wallet;
	}

	public Wallet findByCardNumber(String cardNumber) throws SQLException {
		Wallet wallet = null;
		String query = "select * from wallets where card_number = ?";

		Connection connection = getConnection();
		try (PreparedStatement statement = connection.prepareStatement(query)) {
			statement.setString(1, cardNumber);

			try (ResultSet resultSet = statement.executeQuery()) {
				if (resultSet.next()) {
					wallet = walletMapper.toEntity(resultSet);
				}
			}
		} finally {
			releaseConnection(connection);
		}

		return wallet;
	}

	public Wallet findByCardNumberForUpdate(String cardNumber) throws SQLException {
		Wallet wallet = null;
		String query = "select * from wallets where card_number = ? for update";

		Connection connection = getConnection();
		try (PreparedStatement statement = connection.prepareStatement(query)) {
			statement.setString(1, cardNumber);

			try (ResultSet resultSet = statement.executeQuery()) {
				if (resultSet.next()) {
					wallet = walletMapper.toEntity(resultSet);
				}
			}
		} finally {
			releaseConnection(connection);
		}

		return wallet;
	}

	public Wallet save(Wallet wallet) throws SQLException {
		String query = "insert into wallets (user_id, card_number, balance) values (?, ?, ?)";

		Connection connection = getConnection();
		try (PreparedStatement statement = connection.prepareStatement(query, Statement.RETURN_GENERATED_KEYS)) {
			statement.setObject(1, wallet.getUserId());
			statement.setString(2, wallet.getCardNumber());
			statement.setBigDecimal(3, wallet.getBalance());

			int rowsAffected = statement.executeUpdate();
			if (rowsAffected == 0) {
				throw new WalletCreationException("Wallet creating failed");
			}

			try (ResultSet generatedKeys = statement.getGeneratedKeys()) {
				if (generatedKeys.next()) {
					wallet.setId(generatedKeys.getLong(1));
				}
			}
		} finally {
			releaseConnection(connection);
		}

		return wallet;
	}

	public void update(Wallet wallet) throws SQLException {
		String query = "update wallets " +
				"set user_id = ?, card_number = ?, balance = ? " +
				"where id = ?";

		Connection connection = getConnection();
		try (PreparedStatement statement = connection.prepareStatement(query)) {
			statement.setObject(1, wallet.getUserId());
			statement.setString(2, wallet.getCardNumber());
			statement.setBigDecimal(3, wallet.getBalance());
			statement.setLong(4, wallet.getId());

			int rowsAffected = statement.executeUpdate();
			if (rowsAffected == 0) {
				throw new WalletUpdateException("Wallet updating failed");
			}
		} finally {
			releaseConnection(connection);
		}
	}

}

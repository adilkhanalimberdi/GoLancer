package com.golancer.dao;

import com.golancer.data.model.User;
import com.golancer.exception.user.UserCreationException;
import com.golancer.exception.user.UserNotFoundException;
import com.golancer.exception.user.UserUpdateException;
import com.golancer.mapper.UserMapper;
import org.springframework.stereotype.Repository;

import javax.sql.DataSource;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

@Repository
public class UserDao extends BaseDao {

	private final UserMapper userMapper;

	public UserDao(DataSource dataSource, UserMapper userMapper) {
		super(dataSource);
		this.userMapper = userMapper;
	}

	public Long countExcept(Long userId) throws SQLException {
		String query = "select count(1) " +
				"from users " +
				"where id != ?";

		Connection connection = getConnection();
		try (PreparedStatement statement = connection.prepareStatement(query)) {
			statement.setLong(1, userId);

			try (ResultSet resultSet = statement.executeQuery()) {
				if (resultSet.next()) {
					return resultSet.getLong(1);
				}
			}
		} finally {
			releaseConnection(connection);
		}

		return 0L;
	}

	public User findById(Long id) throws SQLException {
		User user;
		String query = "select * from users where id = ?";

		Connection connection = getConnection();
		try (PreparedStatement statement = connection.prepareStatement(query)) {
			statement.setLong(1, id);

			try (ResultSet resultSet = statement.executeQuery()) {
				if (resultSet.next()) {
					user = userMapper.toEntity(resultSet);
				} else {
					throw new UserNotFoundException("User with id " + id + " not found");
				}
			}
		} finally {
			releaseConnection(connection);
		}

		return user;
	}

	public User findByEmail(String email) throws SQLException {
		User user;
		String query = "select * " +
				"from users " +
				"where email = ?";

		Connection connection = getConnection();
		try (PreparedStatement preparedStatement = connection.prepareStatement(query)) {
			preparedStatement.setString(1, email);

			try (ResultSet resultSet = preparedStatement.executeQuery()) {
				if (resultSet.next()) {
					user = userMapper.toEntity(resultSet);
				} else {
					throw new UserNotFoundException("User with email " + email + " not found");
				}
			}
		} finally {
			releaseConnection(connection);
		}

		return user;
	}

	public boolean existsByEmail(String email) throws SQLException {
		String query = "select exists(select 1 from users where email = ?)";

		Connection connection = getConnection();
		try (PreparedStatement statement = connection.prepareStatement(query)) {
			statement.setString(1, email);

			try (ResultSet resultSet = statement.executeQuery()) {
				resultSet.next();
				return resultSet.getBoolean(1);
			}
		} finally {
			releaseConnection(connection);
		}
	}

	public void updateIsActive(Long id, boolean isActive) throws SQLException {
		String query = "update users " +
				"set is_active = ? " +
				"where id = ?";

		Connection connection = getConnection();
		try (PreparedStatement statement = connection.prepareStatement(query)) {
			statement.setBoolean(1, isActive);
			statement.setLong(2, id);

			int rowsAffected = statement.executeUpdate();

			if (rowsAffected == 0) {
				String message = "User with id " + id + " could not be " + (isActive ? "unbanned" : "banned");
				throw new UserNotFoundException(message);
			}
		} finally {
			releaseConnection(connection);
		}
	}

	public List<User> findAll() throws SQLException {
		List<User> users = new ArrayList<>();
		String query = "select * from users";

		Connection connection = getConnection();
		try (Statement statement = connection.createStatement();
			 ResultSet resultSet = statement.executeQuery(query)) {
			while (resultSet.next()) {
				users.add(userMapper.toEntity(resultSet));
			}
		} finally {
			releaseConnection(connection);
		}

		return users;
	}

	public List<User> findAllExcept(Long excludedUserId) throws SQLException {
		List<User> users = new ArrayList<>();
		String query = "select * from users where id != ? order by is_active, created_at desc";

		Connection connection = getConnection();
		try (PreparedStatement statement = connection.prepareStatement(query)) {
			statement.setLong(1, excludedUserId);

			try (ResultSet resultSet = statement.executeQuery()) {
				while (resultSet.next()) {
					users.add(userMapper.toEntity(resultSet));
				}
			}
		} finally {
			releaseConnection(connection);
		}

		return users;
	}

	public List<User> findAllExceptPaged(Long excludedUserId, Integer limit, Long offset) throws SQLException {
		List<User> users = new ArrayList<>();
		String query = "select * " +
				"from users " +
				"where id != ? " +
				"order by is_active, created_at desc " +
				"limit ? offset ?";

		Connection connection = getConnection();
		try (PreparedStatement statement = connection.prepareStatement(query)) {
			statement.setLong(1, excludedUserId);
			statement.setInt(2, limit);
			statement.setLong(3, offset);

			try (ResultSet resultSet = statement.executeQuery()) {
				while (resultSet.next()) {
					users.add(userMapper.toEntity(resultSet));
				}
			}
		} finally {
			releaseConnection(connection);
		}

		return users;
	}

	public User save(User user) throws SQLException {
		String query = "insert into users (name, email, password, role, preferred_language, is_active)" +
				" values (?, ?, ?, ?, ?, ?)";

		Connection connection = getConnection();
		try (PreparedStatement statement = connection.prepareStatement(query, Statement.RETURN_GENERATED_KEYS)) {
			setParameters(statement, user);

			statement.executeUpdate();

			try (ResultSet keys = statement.getGeneratedKeys()) {
				if (keys.next()) {
					user.setId(keys.getLong(1));
				} else {
					throw new UserCreationException("Creating user failed, no id obtained");
				}
			}

			return user;
		} finally {
			releaseConnection(connection);
		}
	}

	public User update(User user) throws SQLException {
		String query = "update users " +
				"set name = ?, email = ?, password = ?, role = ?, preferred_language = ?, is_active = ?" +
				" where id = ?";

		Connection connection = getConnection();
		try (PreparedStatement statement = connection.prepareStatement(query)) {
			setParameters(statement, user);

			statement.setLong(7, user.getId());

			if (statement.executeUpdate() == 0) {
				throw new UserUpdateException("Updating user failed, no rows affected");
			}
		} finally {
			releaseConnection(connection);
		}

		return user;
	}

	public void delete(Long id) throws SQLException {
		String query = "delete from users where id = ?";

		Connection connection = getConnection();
		try (PreparedStatement statement = connection.prepareStatement(query)) {
			statement.setLong(1, id);

			int rowsAffected = statement.executeUpdate();

			if (rowsAffected == 0) {
				throw new UserNotFoundException("Deleting user with id " + id + " failed");
			}
		} finally {
			releaseConnection(connection);
		}
	}

	private void setParameters(PreparedStatement statement, User user) throws SQLException {
		statement.setString(1, user.getName());
		statement.setString(2, user.getEmail());
		statement.setString(3, user.getPassword());
		statement.setString(4, user.getRole().toString());
		statement.setString(5, user.getPreferredLanguage().toString());
		statement.setBoolean(6, user.isActive());
	}

}

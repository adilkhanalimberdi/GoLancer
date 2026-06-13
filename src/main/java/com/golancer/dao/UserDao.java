package com.golancer.dao;

import com.golancer.data.enums.Language;
import com.golancer.data.model.User;
import com.golancer.data.enums.UserRole;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Repository;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

@Repository
@AllArgsConstructor
public class UserDao {

	private final DataSource dataSource;

	public User findUserByEmail(String email) throws SQLException {
		User user = null;
		String query = "select * from users where email = ?";

		try (Connection connection = dataSource.getConnection();
			PreparedStatement preparedStatement = connection.prepareStatement(query)) {
			preparedStatement.setString(1, email);

			try (ResultSet resultSet = preparedStatement.executeQuery()) {
				if (resultSet.next()) {
					user = User.builder()
							.id(resultSet.getLong("id"))
							.name(resultSet.getString("name"))
							.email(resultSet.getString("email"))
							.password(resultSet.getString("password"))
							.role(UserRole.valueOf(resultSet.getString("role")))
							.preferredLanguage(Language.valueOf(resultSet.getString("preferred_language")))
							.createdAt(resultSet.getTimestamp("created_at"))
							.isActive(resultSet.getBoolean("is_active"))
							.build();
				}
			}
		}

		return user;
	}

}

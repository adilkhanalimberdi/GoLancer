package com.golancer.mapper;

import com.golancer.data.enums.Language;
import com.golancer.data.enums.UserRole;
import com.golancer.data.model.User;
import com.golancer.dto.user.UserProfileDto;
import org.springframework.stereotype.Component;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

@Component
public class UserMapper {

	public User toEntity(ResultSet resultSet) throws SQLException {
		return User.builder()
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

	public void setParameters(PreparedStatement statement, User user) throws SQLException {
		statement.setString(1, user.getName());
		statement.setString(2, user.getEmail());
		statement.setString(3, user.getPassword());
		statement.setString(4, user.getRole().toString());
		statement.setString(5, user.getPreferredLanguage().toString());
		statement.setBoolean(6, user.getIsActive());
	}

	public UserProfileDto toProfileDto(User user) {
		return new UserProfileDto(
				user.getId(),
				user.getName(),
				user.getEmail(),
				user.getRole(),
				user.getCreatedAt(),
				user.getPreferredLanguage(),
				user.getIsActive()
		);
	}

}

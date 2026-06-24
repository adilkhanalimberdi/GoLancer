package com.golancer.mapper;

import com.golancer.data.enums.Language;
import com.golancer.data.enums.UserRole;
import com.golancer.data.model.User;
import com.golancer.dto.user.UserPreviewDto;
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

	public UserPreviewDto toUserPreviewDto(User user) {
		return new UserPreviewDto(
				user.getId(),
				user.getName(),
				user.getEmail(),
				user.getRole(),
				user.getCreatedAt(),
				user.getPreferredLanguage(),
				user.isActive()
		);
	}

}

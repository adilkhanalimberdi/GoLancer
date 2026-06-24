package com.golancer.dto.user;

import com.golancer.data.enums.Language;
import com.golancer.data.enums.UserRole;

import java.sql.Timestamp;

public record UserProfileDto(
		Long id,
		String name,
		String email,
		UserRole role,
		Timestamp createdAt,
		Language preferredLanguage,
		boolean isActive
) {}

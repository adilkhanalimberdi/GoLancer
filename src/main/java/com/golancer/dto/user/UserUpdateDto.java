package com.golancer.dto.user;

import com.golancer.data.enums.Language;
import com.golancer.data.enums.UserRole;

public record UserUpdateDto(
		String name,
		String email,
		String password,
		UserRole role,
		Language preferredLanguage,
		Boolean isActive
) {}

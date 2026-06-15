package com.golancer.dto.user;

import com.golancer.data.enums.Language;
import com.golancer.data.enums.UserRole;

public record UserCreateDto(
		String name,
		String email,
		String password,
		UserRole role,
		Language preferredLanguage
) {}

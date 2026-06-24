package com.golancer.dto.user;

import com.golancer.data.enums.Language;

public record UserProfileUpdateDto(
		String name,
		String email,
		Language preferredLanguage
) {}

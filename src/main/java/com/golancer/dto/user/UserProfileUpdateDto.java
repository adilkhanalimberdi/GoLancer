package com.golancer.dto.user;

import com.golancer.data.enums.Language;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UserProfileUpdateDto(
		@NotBlank(message = "{validation.name.required}")
		@Size(min = 2, max = 50, message = "{validation.name.size}")
		String name,

		@NotBlank(message = "{validation.email.required}")
		@Email(message = "{validation.email.invalid}")
		@Size(min = 5, max = 50, message = "{validation.email.size}")
		String email,

		@NotNull(message = "{validation.language.required}")
		Language preferredLanguage
) {}

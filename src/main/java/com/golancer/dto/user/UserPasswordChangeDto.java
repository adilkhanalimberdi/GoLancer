package com.golancer.dto.user;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UserPasswordChangeDto(
		@NotNull(message = "validation.password.required")
		@Size(min = 6, max = 32, message = "validation.password.size")
		String oldPassword,

		@NotNull(message = "validation.password.required")
		@Size(min = 6, max = 32, message = "validation.password.size")
		String newPassword
) {}

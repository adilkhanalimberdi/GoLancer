package com.golancer.dto.user;

public record UserPasswordChangeDto(
		String oldPassword,
		String newPassword
) {}

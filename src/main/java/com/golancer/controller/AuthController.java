package com.golancer.controller;

import com.golancer.dto.user.UserCreateDto;
import com.golancer.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;

@Controller
@RequiredArgsConstructor
public class AuthController {

	private final UserService userService;

	@GetMapping("/login")
	public String showLoginPage() {
		return "auth/login";
	}

	@GetMapping("/register")
	public String showRegisterPage() {
		return "auth/register";
	}

	@PostMapping("/register")
	public String registerUser(@ModelAttribute UserCreateDto dto) {
		userService.createUser(dto);
		return "redirect:/login?success=true";
	}

}

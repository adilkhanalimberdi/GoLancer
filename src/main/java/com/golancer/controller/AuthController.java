package com.golancer.controller;

import com.golancer.dto.user.UserCreateDto;
import com.golancer.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;

@Controller
@RequiredArgsConstructor
public class AuthController {

	private final UserService userService;

	@Value("${spring.application.name}")
	private String applicationName;

	@GetMapping("/login")
	public String showLoginPage(Model model) {
		model.addAttribute("applicationName", applicationName);

		return "auth/login";
	}

	@GetMapping("/register")
	public String showRegisterPage(Model model) {
		model.addAttribute("applicationName", applicationName);

		return "auth/register";
	}

	@PostMapping("/register")
	public String registerUser(@ModelAttribute UserCreateDto dto) {
		System.out.println(dto.toString());

		userService.createUser(dto);

		return "redirect:/login?success=true";
	}

}

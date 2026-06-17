package com.golancer.controller;

import com.golancer.data.model.User;
import com.golancer.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import java.util.ArrayList;
import java.util.List;

@Controller
@RequestMapping("/admin")
@RequiredArgsConstructor
public class AdminController {

	private final UserService userService;

	@Value("${spring.application.name}")
	private String applicationName;

	@GetMapping("/users")
	public String users(Model model, @AuthenticationPrincipal User user) {
		model.addAttribute("applicationName", applicationName);

		model.addAttribute("users", userService.getAllUsersExcept(user));
		model.addAttribute("currentUser", user);

		return "admin/users-dashboard";
	}

	@PostMapping("/users/ban/{id}")
	public String banUser(@PathVariable("id") Long userId, Model model) {
		userService.banUser(userId);

		return "redirect:/admin/users";
	}

	@PostMapping("/users/unban/{id}")
	public String unbanUser(@PathVariable("id") Long userId, Model model) {
		userService.unbanUser(userId);

		return "redirect:/admin/users";
	}

}

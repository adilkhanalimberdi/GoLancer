package com.golancer.controller;

import com.golancer.data.model.User;
import com.golancer.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.List;

@Controller
@RequiredArgsConstructor
public class MainController {

	private final PasswordEncoder passwordEncoder;
	@Value("${spring.application.name}")
	private String applicationName;

	private final UserService userService;

	@GetMapping("/")
	public String index(Model model, @AuthenticationPrincipal User user) {
		model.addAttribute("applicationName", applicationName);

		model.addAttribute("currentUser", user);

		return "index";
	}

}

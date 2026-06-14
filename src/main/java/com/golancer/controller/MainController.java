package com.golancer.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
@RequiredArgsConstructor
public class MainController {

	@Value("${spring.application.name}")
	private String applicationName;

	@GetMapping("/")
	public String index(Model model) {
		model.addAttribute("applicationName", applicationName);
		return "index";
	}

}

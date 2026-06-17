package com.golancer.controller;

import com.golancer.data.model.User;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

@ControllerAdvice
@RequiredArgsConstructor
public class GlobalModelAdvice {

	@Value("${spring.application.name}")
	private String applicationName;

	@ModelAttribute
	public void addAttribute(
			HttpServletRequest request,
			Model model,
			@AuthenticationPrincipal User user
	) {
		model.addAttribute("applicationName", applicationName);
		model.addAttribute("currentUri", request.getRequestURI());
		model.addAttribute("currentUser", user);
	}

}

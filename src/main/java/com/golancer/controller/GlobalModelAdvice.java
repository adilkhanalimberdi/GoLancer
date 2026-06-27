package com.golancer.controller;

import com.golancer.data.model.CustomUserDetails;
import com.golancer.service.UserService;
import com.golancer.service.WalletService;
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

	@Value("${app.name}")
	private String applicationName;

	private final WalletService walletService;

	@ModelAttribute
	public void addAttribute(
			HttpServletRequest request,
			Model model,
			@AuthenticationPrincipal CustomUserDetails userDetails
	) {
		String contextPath = request.getContextPath();
		String requestUri = request.getRequestURI();

		String currentUri = requestUri.substring(contextPath.length());

		model.addAttribute("applicationName", applicationName);
		model.addAttribute("currentUri", currentUri);
		model.addAttribute("currentUser", userDetails);

		if (userDetails != null) {
			model.addAttribute("wallet", walletService.getWalletByUserId(userDetails.getId()).orElse(null));
		}
	}

}

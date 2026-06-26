package com.golancer.controller;

import com.golancer.data.model.CustomUserDetails;
import com.golancer.data.model.User;
import com.golancer.data.model.Wallet;
import com.golancer.dto.user.UserPasswordChangeDto;
import com.golancer.dto.user.UserProfileUpdateDto;
import com.golancer.service.UserService;
import com.golancer.service.WalletService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import java.util.Optional;

@Controller
@RequestMapping("/settings")
@RequiredArgsConstructor
public class SettingsController {

	private final UserService userService;
	private final WalletService walletService;

	@GetMapping
	@PreAuthorize("hasAnyRole('CLIENT', 'FREELANCER', 'ADMIN')")
	public String showAccountSettingsPage(
			@AuthenticationPrincipal CustomUserDetails userDetails,
			Model model
	) {
		model.addAttribute("currentUser", userService.getUser(userDetails.getId()));

		if (!model.containsAttribute("profileDto")) {
			User user = userService.getUser(userDetails.getId());
			model.addAttribute("profileDto", new UserProfileUpdateDto(user.getName(), user.getEmail(), user.getPreferredLanguage()));
		}

		if (!model.containsAttribute("passwordDto")) {
			model.addAttribute("passwordDto", new UserPasswordChangeDto(null, null));
		}

		return "settings";
	}

	@GetMapping("/wallet")
	@PreAuthorize("hasAnyRole('CLIENT', 'FREELANCER')")
	public String showWalletSettingsPage(@AuthenticationPrincipal CustomUserDetails userDetails, Model model) {
		Optional<Wallet> wallet = walletService.getWalletByUserId(userDetails.getId());
		model.addAttribute("wallet", wallet.orElse(null));
		return "settings";
	}

	@GetMapping("/danger")
	@PreAuthorize("hasAnyRole('CLIENT', 'FREELANCER')")
	public String showDangerZonePage() {
		return "settings";
	}

}

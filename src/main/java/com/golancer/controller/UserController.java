package com.golancer.controller;

import com.golancer.data.model.CustomUserDetails;
import com.golancer.dto.user.UserPasswordChangeDto;
import com.golancer.dto.user.UserProfileUpdateDto;
import com.golancer.notification.ToastNotificationService;
import com.golancer.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/users")
@PreAuthorize("hasAnyRole('CLIENT', 'FREELANCER')")
@RequiredArgsConstructor
public class UserController {

	private final UserService userService;
	private final ToastNotificationService toastNotificationService;

	@GetMapping("/{id}")
	@PreAuthorize("hasAnyRole('CLIENT', 'FREELANCER', 'ADMIN')")
	public String showProfilePage(
			@PathVariable(name = "id") Long userId,
			Model model
	) {
		model.addAttribute("user", userService.getUserProfile(userId));
		return "profile";
	}

	@PostMapping("/profile")
	public String updateUser(
			@AuthenticationPrincipal CustomUserDetails userDetails,
			@ModelAttribute UserProfileUpdateDto dto,
			RedirectAttributes redirectAttributes
	) {
		userService.updateProfile(userDetails.getId(), dto);
		toastNotificationService.sendSuccessToast(redirectAttributes, "You have successfully updated your information!");
		return "redirect:/settings";
	}

	@PostMapping("/password")
	public String updatePassword(
			@AuthenticationPrincipal CustomUserDetails userDetails,
			@ModelAttribute UserPasswordChangeDto dto,
			RedirectAttributes redirectAttributes
	) {
		userService.changePassword(userDetails.getId(), dto);
		toastNotificationService.sendSuccessToast(redirectAttributes, "You have successfully changed password!");
		return "redirect:/settings";
	}

	@PostMapping("/delete")
	public String deleteUser(
			@RequestParam(name = "currentPassword") String password,
			@AuthenticationPrincipal CustomUserDetails userDetails
	) {
		userService.deleteUser(password, userDetails);
		return "redirect:/login";
	}

}

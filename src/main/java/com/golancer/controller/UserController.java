package com.golancer.controller;

import com.golancer.data.model.CustomUserDetails;
import com.golancer.dto.user.UserPasswordChangeDto;
import com.golancer.dto.user.UserProfileUpdateDto;
import com.golancer.notification.ToastNotificationService;
import com.golancer.service.UserService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.util.StringUtils;
import org.springframework.validation.BindingResult;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Slf4j
@Validated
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
			@PathVariable(name = "id") @Min(0) Long userId,
			Model model
	) {
		model.addAttribute("user", userService.getUserProfile(userId));
		return "profile";
	}

	@PostMapping("/profile")
	public String updateUser(
			HttpServletRequest request,
			@AuthenticationPrincipal CustomUserDetails userDetails,
			@Valid @ModelAttribute("profileDto") UserProfileUpdateDto dto,
			BindingResult bindingResult,
			RedirectAttributes redirectAttributes
	) {
		if (bindingResult.hasErrors()) {
			bindingResult.getAllErrors().forEach(error ->
					log.info("Validation message: {}", error.getDefaultMessage()));
			log.warn("Profile update failed due to validation constraints for user Id: {}", userDetails.getId());
			redirectAttributes.addFlashAttribute(BindingResult.MODEL_KEY_PREFIX + "profileDto", bindingResult);
			redirectAttributes.addFlashAttribute("profileDto", dto);
			toastNotificationService.sendErrorToast(request, redirectAttributes, "toast.error.user.invalid.profile-update");
			return "redirect:/settings";
		}

		userService.updateProfile(userDetails.getId(), dto);
		toastNotificationService.sendSuccessToast(request, redirectAttributes, "toast.success.user.updated-profile");
		return "redirect:/settings";
	}

	@PostMapping("/password")
	public String updatePassword(
			HttpServletRequest request,
			@AuthenticationPrincipal CustomUserDetails userDetails,
			@Valid @ModelAttribute("passwordDto") UserPasswordChangeDto dto,
			BindingResult bindingResult,
			RedirectAttributes redirectAttributes
	) {
		if (bindingResult.hasErrors()) {
			log.warn("Password change validation failed for user Id: {}", userDetails.getId());
			redirectAttributes.addFlashAttribute(BindingResult.MODEL_KEY_PREFIX + "passwordDto", bindingResult);
			redirectAttributes.addFlashAttribute("passwordDto", dto);
			toastNotificationService.sendErrorToast(request, redirectAttributes, "toast.error.user.invalid.password");
		}

		userService.changePassword(userDetails.getId(), dto);
		toastNotificationService.sendSuccessToast(request, redirectAttributes, "toast.success.user.changed-password");
		return "redirect:/settings";
	}

	@PostMapping("/delete")
	public String deleteUser(
			HttpServletRequest request,
			@RequestParam(name = "currentPassword") String password,
			@AuthenticationPrincipal CustomUserDetails userDetails,
			RedirectAttributes redirectAttributes
	) {
		if (!StringUtils.hasText(password)) {
			toastNotificationService.sendErrorToast(request, redirectAttributes, "toast.error.user.password-blank");
			return "redirect:/settings/danger";
		}

		userService.deleteUser(password, userDetails);
		return "redirect:/login";
	}

}

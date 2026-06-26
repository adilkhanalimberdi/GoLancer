package com.golancer.controller;

import com.golancer.data.model.CustomUserDetails;
import com.golancer.data.model.PageResult;
import com.golancer.data.model.User;
import com.golancer.notification.ToastNotificationService;
import com.golancer.service.UserService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Administrative controller providing user management controls, dashboard statistics,
 * and secure lifecycle moderation actions such as profile banning and unbanning operations.
 */
@Controller
@RequestMapping("/admin")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

	private final UserService userService;
	private final ToastNotificationService toastNotificationService;

	@GetMapping("/users")
	public String users(
			@RequestParam(name = "page", defaultValue = "0") Integer pageIndex,
			@AuthenticationPrincipal CustomUserDetails userDetails,
			Model model
	) {
		PageResult<User> result = userService.getAllUsersExceptPaged(userDetails.getId(), pageIndex);

		model.addAttribute("users", result.getContent());
		model.addAttribute("page", result.getCurrentPage());
		model.addAttribute("pageSize", result.getPageSize());
		model.addAttribute("currentPage", result.getCurrentPage());
		model.addAttribute("totalElements", result.getTotalElements());
		model.addAttribute("totalPages", result.getTotalPages());
		return "admin/users-dashboard";
	}

	@PostMapping("/users/ban/{id}")
	public String banUser(
			@PathVariable("id") Long userId,
			HttpServletRequest request,
			RedirectAttributes redirectAttributes) {
		userService.banUser(userId);
		toastNotificationService.sendSuccessToast(request, redirectAttributes, "toast.success.admin.banned");
		return "redirect:/admin/users";
	}

	@PostMapping("/users/unban/{id}")
	public String unbanUser(
			@PathVariable("id") Long userId,
			HttpServletRequest request,
			RedirectAttributes redirectAttributes
	) {
		userService.unbanUser(userId);
		toastNotificationService.sendSuccessToast(request, redirectAttributes, "toast.success.admin.unbanned");
		return "redirect:/admin/users";
	}

}

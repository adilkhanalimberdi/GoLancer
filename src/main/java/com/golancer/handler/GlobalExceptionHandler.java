package com.golancer.handler;

import com.golancer.exception.DatabaseException;
import com.golancer.exception.user.UserHaveNotEnoughMoneyException;
import com.golancer.exception.user.UserAlreadyExistsException;
import com.golancer.exception.wallet.InsufficientBalanceException;
import com.golancer.exception.wallet.WalletNotFoundException;
import com.golancer.notification.ToastNotificationService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@ControllerAdvice
@RequiredArgsConstructor
public class GlobalExceptionHandler {

	private final ToastNotificationService toastNotificationService;

	@ExceptionHandler(UserAlreadyExistsException.class)
	public String handleUserAlreadyExistsException(UserAlreadyExistsException ex, Model model) {
		model.addAttribute("error", ex.getMessage());
		return "register";
	}

	@ExceptionHandler(UserHaveNotEnoughMoneyException.class)
	public String handleClientHaveNotEnoughMoneyException(
			UserHaveNotEnoughMoneyException ex,
			HttpServletRequest request,
			RedirectAttributes redirectAttributes,
			Model model
	) {
		toastNotificationService.sendErrorToast(redirectAttributes, "You do not have enough money on your wallet!");
		model.addAttribute("error", ex.getMessage());
		return redirectBack(request);
	}

	@ExceptionHandler(DatabaseException.class)
	public String handleDatabaseException(
			DatabaseException ex,
			HttpServletRequest request,
			RedirectAttributes redirectAttributes,
			Model model
	) {
		toastNotificationService.sendErrorToast(redirectAttributes, "Database error, please try later");
		model.addAttribute("error", ex.getMessage());
		return redirectBack(request);
	}

	@ExceptionHandler(WalletNotFoundException.class)
	public String handleWalletNotFoundException(
			WalletNotFoundException ex,
			HttpServletRequest request,
			RedirectAttributes redirectAttributes,
			Model model
	) {
		toastNotificationService.sendErrorToast(redirectAttributes, "Wallet not found or you do not have wallet on your account");
		model.addAttribute("error", ex.getMessage());
		return redirectBack(request);
	}

	@ExceptionHandler(InsufficientBalanceException.class)
	public String handleInsufficientBalanceException(
			InsufficientBalanceException ex,
			HttpServletRequest request,
			RedirectAttributes redirectAttributes,
			Model model
	) {
		toastNotificationService.sendErrorToast(redirectAttributes, "Insufficient balance, please try again");
		model.addAttribute("error", ex.getMessage());
		return redirectBack(request);
	}

	private String redirectBack(
			HttpServletRequest request
	) {
		String referer = request.getHeader("referer");
		return "redirect:" + (referer != null ? referer : "/");
	}

}

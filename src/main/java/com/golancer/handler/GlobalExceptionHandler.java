package com.golancer.handler;

import com.golancer.exception.DatabaseException;
import com.golancer.exception.ConnectionPoolException;
import com.golancer.exception.clientJob.*;
import com.golancer.exception.contract.*;
import com.golancer.exception.freelanceOffer.*;
import com.golancer.exception.jobApplication.*;
import com.golancer.exception.offerOrder.*;
import com.golancer.exception.user.*;
import com.golancer.exception.wallet.*;
import com.golancer.notification.ToastNotificationService;

import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Slf4j
@ControllerAdvice
@RequiredArgsConstructor
public class GlobalExceptionHandler {

	private final ToastNotificationService toastNotificationService;

	// Registration & Authentication
	@ExceptionHandler(UserAlreadyExistsException.class)
	public String handleUserAlreadyExistsException(UserAlreadyExistsException ex, RedirectAttributes redirectAttributes) {
		log.warn("Registration failed: user already exists. Message: {}", ex.getMessage());
		toastNotificationService.sendErrorToast(redirectAttributes, "An account with this email already exists!");
		return "redirect:/register";
	}

	@ExceptionHandler(PasswordMismatchException.class)
	public String handlePasswordMismatchException(PasswordMismatchException ex, RedirectAttributes redirectAttributes) {
		log.warn("Registration failed: password mismatch. Message: {}", ex.getMessage());
		toastNotificationService.sendErrorToast(redirectAttributes, "Passwords do not match! Please check and try again.");
		return "redirect:/register";
	}

	// Not Found Exceptions (404)
	@ExceptionHandler({
			UserNotFoundException.class,
			ClientJobNotFoundException.class,
			ContractNotFoundException.class,
			FreelanceOfferNotFoundException.class,
			JobApplicationNotFoundException.class,
			OfferOrderNotFoundException.class,
			WalletNotFoundException.class
	})
	public String handleNotFoundExceptions(Exception ex, HttpServletRequest request, RedirectAttributes redirectAttributes) {
		log.error("Resource not found exception triggered: {}", ex.getMessage());

		String userMessage = "Requested resource was not found.";
		switch (ex) {
			case WalletNotFoundException ignored ->
					userMessage = "Wallet not found or you do not have a wallet linked to your account.";
			case ClientJobNotFoundException ignored ->
					userMessage = "The job listing you are looking for does not exist.";
			case FreelanceOfferNotFoundException ignored ->
					userMessage = "The freelance offer was not found.";
			default -> {
			}
		}

		toastNotificationService.sendErrorToast(redirectAttributes, userMessage);
		return redirectBack(request);
	}

	// Business-logic errors & Constraints
	@ExceptionHandler({
			UserHaveNotEnoughMoneyException.class,
			InsufficientBalanceException.class,
			DuplicateApplicationException.class,
			WalletAlreadyInUseException.class
	})
	public String handleBusinessLogicExceptions(Exception ex, HttpServletRequest request, RedirectAttributes redirectAttributes) {
		log.warn("Business logic violation: {}", ex.getMessage());

		String userMessage = "Action cannot be completed due to a business rule violation.";
		if (ex instanceof UserHaveNotEnoughMoneyException || ex instanceof InsufficientBalanceException) {
			userMessage = "You do not have enough money in your wallet to complete this transaction!";
		} else if (ex instanceof DuplicateApplicationException) {
			userMessage = "You have already applied to this job listing!";
		} else if (ex instanceof WalletAlreadyInUseException) {
			userMessage = "This wallet or card number is already linked to another account.";
		}

		toastNotificationService.sendErrorToast(redirectAttributes, userMessage);
		return redirectBack(request);
	}

	// Form errors: Creation & Updating Exceptions
	@ExceptionHandler({
			UserCreationException.class, UserUpdateException.class,
			ClientJobCreationException.class, ClientJobUpdateException.class,
			ContractCreationException.class, ContractUpdateException.class,
			FreelanceOfferCreationException.class, FreelanceOfferUpdateException.class,
			JobApplicationCreationException.class, JobApplicationUpdateException.class,
			OfferOrderCreationException.class, OfferOrderUpdateException.class,
			WalletCreationException.class, WalletUpdateException.class,
			WalletCardNumberGenerateException.class, WalletHasNoUserException.class
	})
	public String handlePersistenceExceptions(Exception ex, HttpServletRequest request, RedirectAttributes redirectAttributes) {
		log.error("Failed to persist or modify database record. Class: {}, Message: {}", ex.getClass().getSimpleName(), ex.getMessage(), ex);

		toastNotificationService.sendErrorToast(redirectAttributes, "Failed to save data. Please check your inputs and try again.");
		return redirectBack(request);
	}

	// Critical & Database Errors
	@ExceptionHandler({DatabaseException.class, ConnectionPoolException.class})
	public String handleSystemDatabaseExceptions(Exception ex, HttpServletRequest request, RedirectAttributes redirectAttributes) {
		log.error("Database Error: ", ex);

		toastNotificationService.sendErrorToast(redirectAttributes, "Database error occurs. Please try again later.");
		return redirectBack(request);
	}

	private String redirectBack(HttpServletRequest request) {
		String referer = request.getHeader("referer");
		return "redirect:" + (referer != null ? referer : "/");
	}
}
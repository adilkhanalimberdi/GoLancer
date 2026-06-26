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

import java.util.Map;

@Slf4j
@ControllerAdvice
@RequiredArgsConstructor
public class GlobalExceptionHandler {

	private final ToastNotificationService toastNotificationService;

	private static final String DEFAULT_NOT_FOUND_KEY = "toast.error.resource.not-found";

	private static final Map<Class<? extends Exception>, String> NOT_FOUND_MESSAGE_KEYS = Map.of(
			WalletNotFoundException.class, "toast.error.wallet.not-found",
			ClientJobNotFoundException.class, "toast.error.job.not-found",
			FreelanceOfferNotFoundException.class, "toast.error.offer.not-found"
	);

	private static final String DEFAULT_BUSINESS_LOGIC_KEY = "toast.error.business-rule.violation";

	private static final Map<Class<? extends Exception>, String> BUSINESS_LOGIC_MESSAGE_KEYS = Map.of(
			UserHaveNotEnoughMoneyException.class, "toast.error.wallet.insufficient-balance",
			InsufficientBalanceException.class, "toast.error.wallet.insufficient-balance",
			DuplicateApplicationException.class, "toast.error.application.duplicate",
			WalletAlreadyInUseException.class, "toast.error.wallet.already-in_use"
	);

	// Registration & Authentication
	@ExceptionHandler(UserAlreadyExistsException.class)
	public String handleUserAlreadyExistsException(
			UserAlreadyExistsException ex,
			HttpServletRequest request,
			RedirectAttributes redirectAttributes
	) {
		log.warn("Registration failed: user already exists. Message: {}", ex.getMessage());
		toastNotificationService.sendErrorToast(request, redirectAttributes, "toast.error.user.already-exists");
		return "redirect:/register";
	}

	@ExceptionHandler(PasswordMismatchException.class)
	public String handlePasswordMismatchException(
			PasswordMismatchException ex,
			HttpServletRequest request,
			RedirectAttributes redirectAttributes
	) {
		log.warn("Registration failed: password mismatch. Message: {}", ex.getMessage());
		toastNotificationService.sendErrorToast(request, redirectAttributes, "toast.error.user.password-mismatch");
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
	public String handleNotFoundExceptions(
			Exception ex,
			HttpServletRequest request,
			RedirectAttributes redirectAttributes
	) {
		log.error("Resource not found exception triggered: {}", ex.getMessage());

		String messageKey = NOT_FOUND_MESSAGE_KEYS.getOrDefault(ex.getClass(), DEFAULT_NOT_FOUND_KEY);

		toastNotificationService.sendErrorToast(request, redirectAttributes, messageKey);
		return redirectBack(request);
	}

	// Business-logic errors & Constraints
	@ExceptionHandler({
			UserHaveNotEnoughMoneyException.class,
			InsufficientBalanceException.class,
			DuplicateApplicationException.class,
			WalletAlreadyInUseException.class
	})
	public String handleBusinessLogicExceptions(
			Exception ex,
			HttpServletRequest request,
			RedirectAttributes redirectAttributes
	) {
		log.warn("Business logic violation: {}", ex.getMessage());

		String messageKey = BUSINESS_LOGIC_MESSAGE_KEYS.getOrDefault(ex.getClass(), DEFAULT_BUSINESS_LOGIC_KEY);

		toastNotificationService.sendErrorToast(request, redirectAttributes, messageKey);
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
	public String handlePersistenceExceptions(
			Exception ex,
			HttpServletRequest request,
			RedirectAttributes redirectAttributes
	) {
		log.error("Failed to persist or modify database record. Class: {}, Message: {}", ex.getClass().getSimpleName(), ex.getMessage(), ex);

		toastNotificationService.sendErrorToast(request, redirectAttributes, "toast.error.forms.create-update");
		return redirectBack(request);
	}

	// Critical & Database Errors
	@ExceptionHandler({DatabaseException.class, ConnectionPoolException.class})
	public String handleSystemDatabaseExceptions(
			Exception ex,
			HttpServletRequest request,
			RedirectAttributes redirectAttributes
	) {
		log.error("Database Error: ", ex);

		toastNotificationService.sendErrorToast(request, redirectAttributes, "toast.error.database");
		return redirectBack(request);
	}

	private String redirectBack(HttpServletRequest request) {
		String referer = request.getHeader("referer");
		return "redirect:" + (referer != null ? referer : "/");
	}
}
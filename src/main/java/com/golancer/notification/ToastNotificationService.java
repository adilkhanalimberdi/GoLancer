package com.golancer.notification;

import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.context.MessageSource;
import org.springframework.stereotype.Service;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.servlet.support.RequestContextUtils;

import java.util.Locale;

@Service
@RequiredArgsConstructor
public class ToastNotificationService implements NotificationService {

	private final MessageSource messageSource;

	private String resolveMessage(HttpServletRequest request, String messageKey, Object... args) {
		Locale locale = RequestContextUtils.getLocale(request);
		return messageSource.getMessage(messageKey, args, locale);
	}

	private void addToastMessage(RedirectAttributes attributes, String toastMessage) {
		attributes.addFlashAttribute("toastMessage", toastMessage);
	}

	public void sendSuccessToast(HttpServletRequest request, RedirectAttributes attributes, String messageKey, Object... args) {
		attributes.addFlashAttribute("toastType", "success");
		addToastMessage(attributes, resolveMessage(request, messageKey, args));
	}

	public void sendSuccessToast(RedirectAttributes attributes, String message) {
		attributes.addFlashAttribute("toastType", "success");
		addToastMessage(attributes, message);
	}

	public void sendErrorToast(HttpServletRequest request, RedirectAttributes attributes, String messageKey, Object... args) {
		attributes.addFlashAttribute("toastType", "error");
		addToastMessage(attributes, resolveMessage(request, messageKey, args));
	}

}

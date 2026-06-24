package com.golancer.notification;

import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Service
public class ToastNotificationService implements NotificationService {

	private void addToastMessage(RedirectAttributes attributes, String toastMessage) {
		attributes.addFlashAttribute("toastMessage", toastMessage);
	}

	public void sendSuccessToast(RedirectAttributes attributes, String message) {
		attributes.addFlashAttribute("toastType", "success");
		addToastMessage(attributes, message);
	}

	public void sendErrorToast(RedirectAttributes attributes, String message) {
		attributes.addFlashAttribute("toastType", "error");
		addToastMessage(attributes, message);
	}

}

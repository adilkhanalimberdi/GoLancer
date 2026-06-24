package com.golancer.util;

import org.springframework.stereotype.Component;

@Component("walletUtils")
public class WalletUtils {

	public String formatCardNumber(String cardNumber) {
		return cardNumber.replaceAll("(.{4})(?!$)", "$1 ");
	}

	public String hideCardNumber(String cardNumber) {
		return "**** **** **** " + cardNumber.substring(12);
	}

	public String normalizeCardNumber(String cardNumber) {
		return cardNumber.replaceAll(" ", "");
	}

}

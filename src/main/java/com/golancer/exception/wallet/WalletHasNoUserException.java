package com.golancer.exception.wallet;

public class WalletHasNoUserException extends RuntimeException {
	public WalletHasNoUserException(String message) {
		super(message);
	}
}

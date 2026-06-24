package com.golancer.exception.wallet;

public class WalletAlreadyInUseException extends RuntimeException {
	public WalletAlreadyInUseException(String message) {
		super(message);
	}
}

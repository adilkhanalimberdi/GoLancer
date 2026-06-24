package com.golancer.exception.wallet;

import lombok.Getter;

@Getter
public class InsufficientBalanceException extends RuntimeException {

	public InsufficientBalanceException(String message) {
		super(message);
	}

}

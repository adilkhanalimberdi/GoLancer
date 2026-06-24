package com.golancer.exception.user;

public class UserHaveNotEnoughMoneyException extends RuntimeException {
	public UserHaveNotEnoughMoneyException(String message) {
		super(message);
	}
}

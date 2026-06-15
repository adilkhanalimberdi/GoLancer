package com.golancer.exception.contract;

public class ContractNotFoundException extends RuntimeException {
	public ContractNotFoundException(String message) {
		super(message);
	}
}

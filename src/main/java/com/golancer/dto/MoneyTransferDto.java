package com.golancer.dto;

import java.math.BigDecimal;

public record MoneyTransferDto(
		String senderCardNumber,
		String receiverCardNumber,
		BigDecimal amount
) {}

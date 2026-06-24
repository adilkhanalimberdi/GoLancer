package com.golancer.dto.wallet;

import java.math.BigDecimal;

public record MoneyTransferDto(
		String senderCardNumber,
		String receiverCardNumber,
		BigDecimal amount
) {}

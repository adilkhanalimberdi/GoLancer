package com.golancer.dto.contract;

import com.golancer.data.enums.ContractStatus;

import java.math.BigDecimal;

public record ContractUpdateDto(
		BigDecimal agreedPrice,
		ContractStatus status
) {}

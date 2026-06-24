package com.golancer.dto.contract;

import com.golancer.data.enums.JobType;

import java.math.BigDecimal;

public record ContractSourceInfo(
		String title,
		JobType jobType,
		BigDecimal hourlyRate
) {}
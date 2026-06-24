package com.golancer.dto.contract;

import com.golancer.data.enums.ContractStatus;
import com.golancer.data.enums.JobType;
import com.golancer.data.enums.UserRole;

import java.math.BigDecimal;
import java.sql.Timestamp;

public record ContractSummaryDto(
		Long contractId,
		String title,
		Long counterpartyId,
		String counterpartyName,
		UserRole counterpartyRole,
		JobType jobType,
		BigDecimal hourlyRate,
		BigDecimal agreedPrice,
		ContractStatus status,
		Timestamp createdAt
) {}

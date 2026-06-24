package com.golancer.dto.offerOrder;

import com.golancer.data.enums.SubmissionStatus;

import java.math.BigDecimal;
import java.sql.Timestamp;

public record OrderPreviewDto(
		Long offerId,
		String title,
		Long freelancerId,
		String freelancerName,
		Timestamp createdAt,
		Integer estimatedHours,
		BigDecimal totalPrice,
		SubmissionStatus status
) {}

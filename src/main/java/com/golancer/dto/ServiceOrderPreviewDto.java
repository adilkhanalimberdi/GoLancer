package com.golancer.dto;

import com.golancer.data.enums.SubmissionStatus;

public record ServiceOrderPreviewDto(
		Long customerId,
		String customerName,
		Long orderId,
		Integer estimatedHours,
		SubmissionStatus orderStatus
) {}

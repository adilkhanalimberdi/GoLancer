package com.golancer.dto.offerOrder;

import com.golancer.data.enums.SubmissionStatus;

public record OrderCustomerPreviewDto(
		Long customerId,
		String customerName,
		Long orderId,
		Integer estimatedHours,
		SubmissionStatus orderStatus
) {}

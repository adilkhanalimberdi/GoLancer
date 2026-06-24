package com.golancer.dto.offerOrder;

import com.golancer.data.enums.SubmissionStatus;

public record OrderUpdateDto(
		Integer estimatedHours,
		SubmissionStatus status
) {}

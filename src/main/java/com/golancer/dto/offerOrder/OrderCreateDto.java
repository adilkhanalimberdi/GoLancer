package com.golancer.dto.offerOrder;

import com.golancer.data.enums.SubmissionStatus;

public record OrderCreateDto(
		Integer estimatedHours,
		SubmissionStatus status
) {}
package com.golancer.dto.offerOrder;

import com.golancer.data.enums.SubmissionStatus;

public record OfferOrderCreateDto(
		Integer estimatedHours,
		SubmissionStatus status
) {}
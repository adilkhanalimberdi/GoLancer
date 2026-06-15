package com.golancer.dto.offerOrder;

import com.golancer.data.enums.SubmissionStatus;

public record OfferOrderUpdateDto(
		Integer estimatedHours,
		SubmissionStatus status
) {}

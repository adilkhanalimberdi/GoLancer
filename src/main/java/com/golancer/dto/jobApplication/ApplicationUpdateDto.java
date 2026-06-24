package com.golancer.dto.jobApplication;

import com.golancer.data.enums.SubmissionStatus;

import java.math.BigDecimal;

public record ApplicationUpdateDto(
		String coverLetter,
		BigDecimal proposedPrice,
		SubmissionStatus status
) {}

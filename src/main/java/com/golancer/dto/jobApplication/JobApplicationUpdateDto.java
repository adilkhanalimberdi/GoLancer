package com.golancer.dto.jobApplication;

import com.golancer.data.enums.SubmissionStatus;

import java.math.BigDecimal;

public record JobApplicationUpdateDto(
		String coverLetter,
		BigDecimal purposedPrice,
		SubmissionStatus status
) {}

package com.golancer.dto.jobApplication;

import com.golancer.data.enums.SubmissionStatus;

import java.math.BigDecimal;

public record ApplicantPreviewDto(
		Long applicantId,
		String applicantName,
		Long applicationId,
		String coverLetter,
		BigDecimal proposedPrice,
		SubmissionStatus status
) {}

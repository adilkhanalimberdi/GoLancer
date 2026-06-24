package com.golancer.dto.jobApplication;

import com.golancer.data.enums.JobType;
import com.golancer.data.enums.SubmissionStatus;

import java.math.BigDecimal;
import java.sql.Timestamp;

public record ApplicationPreviewDto(
		Long clientId,
		String clientName,
		Long jobId,
		String jobTitle,
		JobType jobType,
		Long applicationId,
		Timestamp applicationCreatedAt,
		BigDecimal applicationProposedPrice,
		SubmissionStatus applicationStatus
) {}

package com.golancer.dto;

import com.golancer.data.enums.JobStatus;
import com.golancer.data.enums.JobType;

import java.math.BigDecimal;
import java.sql.Timestamp;

public record MyJobPreviewDto(
		Long id,
		String title,
		JobStatus status,
		Timestamp createdAt,
		BigDecimal budget,
		JobType jobType
) {}

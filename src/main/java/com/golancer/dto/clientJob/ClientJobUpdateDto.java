package com.golancer.dto.clientJob;

import com.golancer.data.enums.ExperienceLevel;
import com.golancer.data.enums.JobStatus;
import com.golancer.data.enums.JobType;
import com.golancer.data.enums.Language;

import java.math.BigDecimal;

public record ClientJobUpdateDto(
		String title,
		String description,
		JobType jobType,
		ExperienceLevel experienceLevel,
		BigDecimal budget,
		JobStatus status,
		Language language
) {}

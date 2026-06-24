package com.golancer.dto.clientJob;

import com.golancer.data.enums.ExperienceLevel;
import com.golancer.data.enums.JobType;
import com.golancer.data.enums.Language;

import java.math.BigDecimal;

public record ClientJobCreateDto(
		String title,
		String description,
		JobType jobType,
		ExperienceLevel experienceLevel,
		BigDecimal budget,
		Language language
) {}

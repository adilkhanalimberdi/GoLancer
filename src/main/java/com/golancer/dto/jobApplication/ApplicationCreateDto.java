package com.golancer.dto.jobApplication;

import java.math.BigDecimal;

public record ApplicationCreateDto(
		String coverLetter,
		BigDecimal proposedPrice
) {}

package com.golancer.dto.jobApplication;

import java.math.BigDecimal;

public record JobApplicationCreateDto(
		String coverLetter,
		BigDecimal proposedPrice
) {}

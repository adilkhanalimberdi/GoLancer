package com.golancer.dto.freelanceOffer;

import com.golancer.data.enums.Language;

import java.math.BigDecimal;

public record FreelanceOfferCreateDto(
		String title,
		String description,
		BigDecimal hourlyRate,
		Language language
) {}

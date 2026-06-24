package com.golancer.dto.freelanceOffer;

import com.golancer.data.enums.Language;
import com.golancer.data.enums.OfferStatus;

import java.math.BigDecimal;

public record OfferUpdateDto(
		String title,
		String description,
		BigDecimal hourlyRate,
		OfferStatus status,
		Language language
) {}

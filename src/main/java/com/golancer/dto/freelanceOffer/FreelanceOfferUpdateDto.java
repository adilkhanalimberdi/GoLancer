package com.golancer.dto.freelanceOffer;

import com.golancer.data.enums.Language;
import com.golancer.data.enums.OfferStatus;

import java.math.BigDecimal;

public record FreelanceOfferUpdateDto(
		String title,
		String description,
		BigDecimal hourlyRate,
		OfferStatus status,
		Language language
) {}

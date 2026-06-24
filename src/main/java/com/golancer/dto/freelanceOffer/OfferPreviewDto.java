package com.golancer.dto.freelanceOffer;

import com.golancer.data.enums.Language;
import com.golancer.data.enums.OfferStatus;

import java.math.BigDecimal;
import java.sql.Timestamp;

public record OfferPreviewDto(
		Long id,
		String title,
		String description,
		BigDecimal hourlyRate,
		OfferStatus status,
		Timestamp createdAt,
		Language language,

		Long freelancerId,
		String freelancerName
) {}

package com.golancer.dto.freelanceOffer;

import com.golancer.data.enums.OfferStatus;

import java.math.BigDecimal;
import java.sql.Timestamp;

public record OfferSummaryDto(
		Long serviceId,
		String title,
		OfferStatus status,
		BigDecimal hourlyRate,
		Timestamp createdAt
) {}

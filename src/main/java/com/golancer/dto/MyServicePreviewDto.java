package com.golancer.dto;

import com.golancer.data.enums.OfferStatus;

import java.math.BigDecimal;
import java.sql.Timestamp;

public record MyServicePreviewDto(
		Long serviceId,
		String title,
		OfferStatus status,
		BigDecimal hourlyRate,
		Timestamp createdAt
) {}

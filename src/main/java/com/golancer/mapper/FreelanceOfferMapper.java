package com.golancer.mapper;

import com.golancer.data.enums.Language;
import com.golancer.data.enums.OfferStatus;
import com.golancer.data.model.FreelanceOffer;
import com.golancer.dto.freelanceOffer.OfferPreviewDto;
import org.springframework.stereotype.Component;

import java.sql.ResultSet;
import java.sql.SQLException;

@Component
public class FreelanceOfferMapper {

	public FreelanceOffer toEntity(ResultSet resultSet) throws SQLException {
		return FreelanceOffer.builder()
				.id(resultSet.getLong("id"))
				.title(resultSet.getString("title"))
				.description(resultSet.getString("description"))
				.freelancerId(resultSet.getLong("freelancer_id"))
				.hourlyRate(resultSet.getBigDecimal("hourly_rate"))
				.status(OfferStatus.valueOf(resultSet.getString("status")))
				.createdAt(resultSet.getTimestamp("created_at"))
				.language(Language.valueOf(resultSet.getString("language")))
				.build();
	}

	public OfferPreviewDto toOfferPreviewDto(ResultSet resultSet) throws SQLException {
		return new OfferPreviewDto(
				resultSet.getLong("id"),
				resultSet.getString("title"),
				resultSet.getString("description"),
				resultSet.getBigDecimal("hourly_rate"),
				OfferStatus.valueOf(resultSet.getString("status")),
				resultSet.getTimestamp("created_at"),
				Language.valueOf(resultSet.getString("language")),
				resultSet.getLong("freelancer_id"),
				resultSet.getString("freelancer_name")
		);
	}

}

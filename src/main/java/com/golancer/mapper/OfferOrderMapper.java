package com.golancer.mapper;

import com.golancer.data.enums.SubmissionStatus;
import com.golancer.data.model.OfferOrder;
import org.springframework.stereotype.Component;

import java.sql.ResultSet;
import java.sql.SQLException;

@Component
public class OfferOrderMapper {

	public OfferOrder toEntity(ResultSet resultSet) throws SQLException {
		return OfferOrder.builder()
				.id(resultSet.getLong("id"))
				.offerId(resultSet.getLong("offer_id"))
				.clientId(resultSet.getLong("client_id"))
				.estimatedHours(resultSet.getInt("estimated_hours"))
				.status(SubmissionStatus.valueOf(resultSet.getString("status")))
				.createAt(resultSet.getTimestamp("create_at"))
				.build();
	}

}

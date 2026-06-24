package com.golancer.mapper;

import com.golancer.data.enums.OfferStatus;
import com.golancer.data.enums.SubmissionStatus;
import com.golancer.data.model.OfferOrder;
import com.golancer.dto.freelanceOffer.OfferSummaryDto;
import com.golancer.dto.offerOrder.OrderPreviewDto;
import com.golancer.dto.offerOrder.OrderCustomerPreviewDto;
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
				.createdAt(resultSet.getTimestamp("created_at"))
				.build();
	}

	public OrderPreviewDto toOrderPreviewDto(ResultSet resultSet) throws SQLException {
		return new OrderPreviewDto(
				resultSet.getLong("offer_id"),
				resultSet.getString("title"),
				resultSet.getLong("freelancer_id"),
				resultSet.getString("freelancer_name"),
				resultSet.getTimestamp("created_at"),
				resultSet.getInt("estimated_hours"),
				resultSet.getBigDecimal("total_price"),
				SubmissionStatus.valueOf(resultSet.getString("status"))
		);
	}

	public OfferSummaryDto toOfferSummaryDto(ResultSet resultSet) throws SQLException {
		return new OfferSummaryDto(
				resultSet.getLong("service_id"),
				resultSet.getString("service_title"),
				OfferStatus.valueOf(resultSet.getString("service_status")),
				resultSet.getBigDecimal("service_hourly_rate"),
				resultSet.getTimestamp("service_created_at")
		);
	}

	public OrderCustomerPreviewDto toOrderCustomerPreviewDto(ResultSet resultSet) throws SQLException {
		return new OrderCustomerPreviewDto(
				resultSet.getLong("customer_id"),
				resultSet.getString("customer_name"),
				resultSet.getLong("order_id"),
				resultSet.getInt("order_estimated_hours"),
				SubmissionStatus.valueOf(resultSet.getString("order_status"))
		);
	}

}

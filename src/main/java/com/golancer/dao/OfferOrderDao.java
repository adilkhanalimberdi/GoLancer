package com.golancer.dao;

import com.golancer.data.enums.SubmissionStatus;
import com.golancer.data.model.OfferOrder;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Repository;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

@Repository
@AllArgsConstructor
public class OfferOrderDao {

	private DataSource dataSource;

	public List<OfferOrder> findAll() throws SQLException {
		List<OfferOrder> offerOrders = new ArrayList<>();
		String query = "select * from offer_orders";

		try (Connection connection = dataSource.getConnection();
			 Statement statement = connection.createStatement();
			 ResultSet resultSet = statement.executeQuery(query)) {
			while (resultSet.next()) {
				OfferOrder offerOrder = OfferOrder.builder()
						.id(resultSet.getLong("id"))
						.offerId(resultSet.getLong("offer_id"))
						.clientId(resultSet.getLong("client_id"))
						.estimatedHours(resultSet.getInt("estimated_hours"))
						.status(SubmissionStatus.valueOf(resultSet.getString("status")))
						.createAt(resultSet.getTimestamp("created_at"))
						.build();
				offerOrders.add(offerOrder);
			}
		}

		return offerOrders;
	}

}

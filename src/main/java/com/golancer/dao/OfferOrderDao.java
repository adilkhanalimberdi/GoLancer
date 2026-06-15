package com.golancer.dao;

import com.golancer.data.enums.SubmissionStatus;
import com.golancer.data.model.OfferOrder;
import com.golancer.exception.offerOrder.OfferOrderCreationException;
import com.golancer.exception.offerOrder.OfferOrderNotFoundException;
import com.golancer.exception.offerOrder.OfferOrderUpdateException;
import com.golancer.mapper.OfferOrderMapper;
import org.springframework.stereotype.Repository;

import javax.sql.DataSource;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

@Repository
public class OfferOrderDao extends BaseDao {

	private final OfferOrderMapper offerOrderMapper;

	public OfferOrderDao(DataSource dataSource, OfferOrderMapper offerOrderMapper) {
		super(dataSource);
		this.offerOrderMapper = offerOrderMapper;
	}

	public OfferOrder findById(Long id) throws SQLException {
		OfferOrder offerOrder;
		String query = "select * from offer_orders where id = ?";

		Connection connection = getConnection();
		try (PreparedStatement statement = connection.prepareStatement(query)) {
			statement.setLong(1, id);

			try (ResultSet resultSet = statement.executeQuery()) {
				if (resultSet.next()) {
					offerOrder = offerOrderMapper.toEntity(resultSet);
				} else {
					throw new OfferOrderNotFoundException("Offer with id " + id + " not found");
				}
			}
		} finally {
			releaseConnection(connection);
		}

		return offerOrder;
	}

	public List<OfferOrder> findAll() throws SQLException {
		List<OfferOrder> offerOrders = new ArrayList<>();
		String query = "select * from offer_orders";

		Connection connection = getConnection();
		try (Statement statement = connection.createStatement();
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
		} finally {
			releaseConnection(connection);
		}

		return offerOrders;
	}

	public OfferOrder save(OfferOrder offerOrder) throws SQLException {
		String query = "insert into offer_orders (offer_id, client_id, estimated_hours, status)" +
				"values (?, ?, ?, ?)";

		Connection connection = getConnection();
		try (PreparedStatement statement = connection.prepareStatement(query, Statement.RETURN_GENERATED_KEYS)) {
			statement.setLong(1, offerOrder.getOfferId());
			statement.setLong(2, offerOrder.getClientId());
			statement.setInt(3, offerOrder.getEstimatedHours());
			statement.setString(4, offerOrder.getStatus().name());

			statement.executeUpdate();

			try (ResultSet resultSet = statement.getGeneratedKeys()) {
				if (resultSet.next()) {
					offerOrder.setId(resultSet.getLong(1));
				} else {
					throw new OfferOrderCreationException("Creating offer order failed, no id obtained");
				}
			}
		} finally {
			releaseConnection(connection);
		}

		return offerOrder;
	}

	public OfferOrder update(OfferOrder offerOrder) throws SQLException {
		String query = "update offer_orders " +
				"set estimated_hours = ?, status = ? " +
				"where id = ?";

		Connection connection = getConnection();
		try (PreparedStatement statement = connection.prepareStatement(query)) {
			statement.setInt(1, offerOrder.getEstimatedHours());
			statement.setString(2, offerOrder.getStatus().name());
			statement.setLong(3, offerOrder.getId());

			int rowsAffected = statement.executeUpdate();

			if (rowsAffected == 0) {
				throw new OfferOrderUpdateException("Updating offer order failed, no rows affected");
			}
		} finally {
			releaseConnection(connection);
		}

		return offerOrder;
	}

	public void delete(Long id) throws SQLException {
		String query = "delete from offer_orders where id = ?";

		Connection connection = getConnection();
		try (PreparedStatement statement = connection.prepareStatement(query)) {
			statement.setLong(1, id);

			if (statement.executeUpdate() == 0) {
				throw new OfferOrderNotFoundException("Deleting offer order with id " + id + " failed");
			}
		} finally {
			releaseConnection(connection);
		}
	}

}

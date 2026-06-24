package com.golancer.dao;

import com.golancer.data.enums.SubmissionStatus;
import com.golancer.data.model.OfferOrder;
import com.golancer.dto.freelanceOffer.OfferSummaryDto;
import com.golancer.dto.offerOrder.OrderPreviewDto;
import com.golancer.dto.offerOrder.OrderCustomerPreviewDto;
import com.golancer.exception.offerOrder.OfferOrderCreationException;
import com.golancer.exception.offerOrder.OfferOrderNotFoundException;
import com.golancer.exception.offerOrder.OfferOrderUpdateException;
import com.golancer.mapper.OfferOrderMapper;
import org.springframework.stereotype.Repository;

import javax.sql.DataSource;
import java.sql.*;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Repository
public class OfferOrderDao extends BaseDao {

	private final OfferOrderMapper offerOrderMapper;

	public OfferOrderDao(DataSource dataSource, OfferOrderMapper offerOrderMapper) {
		super(dataSource);
		this.offerOrderMapper = offerOrderMapper;
	}

	public Long countByClientId(Long clientId) throws SQLException {
		String query = "select count(1) from offer_orders where client_id = ?";

		Connection connection = getConnection();
		try (PreparedStatement statement = connection.prepareStatement(query)) {
			statement.setLong(1, clientId);

			try (ResultSet resultSet = statement.executeQuery()) {
				if (resultSet.next()) {
					return resultSet.getLong(1);
				}
			}
		} finally {
			releaseConnection(connection);
		}

		return 0L;
	}

	public OfferOrder findById(Long id) throws SQLException {
		OfferOrder offerOrder = null;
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

	public OfferOrder findByOfferIdAndClientId(Long offerId, Long clientId) throws SQLException {
		OfferOrder offerOrder = null;
		String query = "select * from offer_orders " +
				"where offer_id = ? and client_id = ? " +
				"order by created_at desc";

		Connection connection = getConnection();
		try (PreparedStatement statement = connection.prepareStatement(query)) {
			statement.setLong(1, offerId);
			statement.setLong(2, clientId);

			try (ResultSet resultSet = statement.executeQuery()) {
				if (resultSet.next()) {
					offerOrder = offerOrderMapper.toEntity(resultSet);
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
				offerOrders.add(offerOrderMapper.toEntity(resultSet));
			}
		} finally {
			releaseConnection(connection);
		}

		return offerOrders;
	}

	public Map<OfferSummaryDto, List<OrderCustomerPreviewDto>> findOffersWithOrdersByFreelancerId(Long freelancerId) throws SQLException {
		Map<Long, OfferSummaryDto> servicesById = new LinkedHashMap<>();
		Map<Long, List<OrderCustomerPreviewDto>> ordersByServiceId = new LinkedHashMap<>();
		String query = "select fo.id as service_id, " +
				"       fo.title as service_title, " +
				"       fo.status as service_status, " +
				"       fo.hourly_rate as service_hourly_rate, " +
				"       fo.created_at as service_created_at, " +
				"       u.id as customer_id, " +
				"       u.name as customer_name, " +
				"       oo.id as order_id, " +
				"       oo.estimated_hours as order_estimated_hours, " +
				"		oo.status as order_status " +
				"from freelance_offers fo " +
				"left join offer_orders oo on fo.id = oo.offer_id " +
				"left join users u on u.id = oo.client_id " +
				"where fo.freelancer_id = ? " +
				"order by oo.created_at desc";

		Connection connection = getConnection();
		try (PreparedStatement statement = connection.prepareStatement(query)) {
			statement.setLong(1, freelancerId);

			try (ResultSet resultSet = statement.executeQuery()) {
				while (resultSet.next()) {
					Long serviceId = resultSet.getLong("service_id");

					OfferSummaryDto service = offerOrderMapper.toOfferSummaryDto(resultSet);
					servicesById.putIfAbsent(serviceId, service);

					Long orderId = resultSet.getLong("order_id");
					if (!resultSet.wasNull()) {
						OrderCustomerPreviewDto order = offerOrderMapper.toOrderCustomerPreviewDto(resultSet);
						ordersByServiceId
								.computeIfAbsent(serviceId, k -> new ArrayList<>())
								.add(order);
					} else {
						ordersByServiceId.putIfAbsent(serviceId, new ArrayList<>());
					}
				}
			}
		} finally {
			releaseConnection(connection);
		}

		Map<OfferSummaryDto, List<OrderCustomerPreviewDto>> result = new LinkedHashMap<>();
		servicesById.forEach((serviceId, service) -> result.put(service, ordersByServiceId.get(serviceId)));

		return result;
	}

	public List<OfferOrder> findAllByClientId(Long clientId) throws SQLException {
		List<OfferOrder> orders = new ArrayList<>();
		String query = "select * from offer_orders where client_id = ?";

		Connection connection = getConnection();
		try (PreparedStatement statement = connection.prepareStatement(query)) {
			statement.setLong(1, clientId);
			try (ResultSet resultSet = statement.executeQuery()) {
				while (resultSet.next()) {
					orders.add(offerOrderMapper.toEntity(resultSet));
				}
			}
		} finally {
			releaseConnection(connection);
		}

		return orders;
	}

	public List<OrderPreviewDto> findAllOrderPreviewsByClientIdPaged(Long clientId, Integer limit, Long offset) throws SQLException {
		List<OrderPreviewDto> result = new ArrayList<>();
		String query = "select fo.id as offer_id, " +
				"		fo.title as title, " +
				"		u.id as freelancer_id, " +
				"       u.name as freelancer_name, " +
				"       o.created_at as created_at, " +
				"       o.estimated_hours as estimated_hours, " +
				"       (o.estimated_hours * fo.hourly_rate) as total_price, " +
				"       o.status as status " +
				"from offer_orders o " +
				"join freelance_offers fo on fo.id = o.offer_id " +
				"join users u on fo.freelancer_id = u.id " +
				"where o.client_id = ? " +
				"order by o.created_at desc " +
				"limit ? offset ?";

		Connection connection = getConnection();
		try (PreparedStatement statement = connection.prepareStatement(query)) {
			statement.setLong(1, clientId);
			statement.setInt(2, limit);
			statement.setLong(3, offset);

			try (ResultSet resultSet = statement.executeQuery()) {
				while (resultSet.next()) {
					result.add(offerOrderMapper.toOrderPreviewDto(resultSet));
				}
			}
		} finally {
			releaseConnection(connection);
		}

		return result;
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

	public void updateStatus(Long orderId, SubmissionStatus status) throws SQLException {
		String query = "update offer_orders " +
				"set status = ? " +
				"where id = ?";

		Connection connection = getConnection();
		try (PreparedStatement statement = connection.prepareStatement(query)) {
			statement.setString(1, status.name());
			statement.setLong(2, orderId);

			int rowsAffected = statement.executeUpdate();
			if (rowsAffected == 0) {
				throw new OfferOrderUpdateException("Updating offer order failed, no rows affected");
			}
		} finally {
			releaseConnection(connection);
		}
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

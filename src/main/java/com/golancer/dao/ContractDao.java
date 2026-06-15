package com.golancer.dao;

import com.golancer.data.enums.ContractStatus;
import com.golancer.data.model.Contract;
import com.golancer.exception.contract.ContractCreationException;
import com.golancer.exception.contract.ContractNotFoundException;
import com.golancer.exception.contract.ContractUpdateException;
import com.golancer.mapper.ContractMapper;
import org.springframework.stereotype.Repository;
import javax.sql.DataSource;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

@Repository
public class ContractDao extends BaseDao {

	private final ContractMapper contractMapper;

	public ContractDao(DataSource dataSource, ContractMapper contractMapper) {
		super(dataSource);
		this.contractMapper = contractMapper;
	}

	public Contract findById(long id) throws SQLException {
		Contract contract;
		String query = "select * from contracts where id = ?";

		Connection connection = getConnection();
		try (PreparedStatement statement = connection.prepareStatement(query)) {
			statement.setLong(1, id);

			try (ResultSet resultSet = statement.executeQuery()) {
				if (resultSet.next()) {
					contract = contractMapper.toEntity(resultSet);
				} else {
					throw new ContractNotFoundException("Contract with id " + id + " not found");
				}
			}
		} finally {
			releaseConnection(connection);
		}

		return contract;
	}

	public List<Contract> findAll() throws SQLException {
		List<Contract> contracts = new ArrayList<>();
		String query = "select * from contracts";

		Connection connection = getConnection();
		try (Statement statement = connection.createStatement();
			 ResultSet resultSet = statement.executeQuery(query)) {
			while (resultSet.next()) {
				Contract contract = Contract.builder()
						.id(resultSet.getLong("id"))
						.applicationId(resultSet.getLong("application_id"))
						.orderId(resultSet.getLong("order_id"))
						.agreedPrice(resultSet.getBigDecimal("agreed_price"))
						.status(ContractStatus.valueOf(resultSet.getString("status")))
						.createAt(resultSet.getTimestamp("created_at"))
						.build();
				contracts.add(contract);
			}
		} finally {
			releaseConnection(connection);
		}

		return contracts;
	}

	public Contract save(Contract contract) throws SQLException {
		String query = "insert into contracts (application_id, order_id, agreed_price, status) " +
				"values (?, ?, ?, ?)";

		Connection connection = getConnection();
		try (PreparedStatement statement = connection.prepareStatement(query, Statement.RETURN_GENERATED_KEYS)) {
			statement.setObject(1, contract.getApplicationId());
			statement.setObject(2, contract.getOrderId());
			statement.setBigDecimal(3, contract.getAgreedPrice());
			statement.setString(4, contract.getStatus().toString());

			statement.executeUpdate();

			try (ResultSet resultSet = statement.getGeneratedKeys()) {
				if (resultSet.next()) {
					contract.setId(resultSet.getLong(1));
				} else {
					throw new ContractCreationException("Creating contract failed, no id obtained");
				}
			}
		} finally {
			releaseConnection(connection);
		}

		return contract;
	}

	public Contract update(Contract contract) throws SQLException {
		String query = "update contracts " +
				"set agreed_price = ?, status = ? " +
				"where id = ?";

		Connection connection = getConnection();
		try (PreparedStatement statement = connection.prepareStatement(query)) {
			statement.setBigDecimal(1, contract.getAgreedPrice());
			statement.setString(2, contract.getStatus().toString());
			statement.setLong(3, contract.getId());

			int rowsAffected = statement.executeUpdate();

			if (rowsAffected == 0) {
				throw new ContractUpdateException("Updating contract failed, no rows affected");
			}
		} finally {
			releaseConnection(connection);
		}

		return contract;
	}

	public void delete(Long id) throws SQLException {
		String query = "delete from contracts where id = ?";

		Connection connection = getConnection();
		try (PreparedStatement statement = connection.prepareStatement(query)) {
			statement.setLong(1, id);

			if (statement.executeUpdate() == 0) {
				throw new ContractNotFoundException("Contract with id " + id + " not found");
			}
		} finally {
			releaseConnection(connection);
		}
	}

}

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
				contracts.add(contractMapper.toEntity(resultSet));
			}
		} finally {
			releaseConnection(connection);
		}

		return contracts;
	}

	private List<Contract> findByFilter(String column, Long id, ContractStatus status) throws SQLException {
		List<Contract> contracts = new ArrayList<>();
		String query = "select * from contracts where " + column + " = ?" +
				(status != null ? " and status = ?" : "") +
				" order by created_at desc";

		Connection connection = getConnection();
		try (PreparedStatement statement = connection.prepareStatement(query)) {
			statement.setLong(1, id);
			if (status != null) {
				statement.setString(2, status.toString());
			}

			try (ResultSet resultSet = statement.executeQuery()) {
				while (resultSet.next()) {
					contracts.add(contractMapper.toEntity(resultSet));
				}
			}
		} finally {
			releaseConnection(connection);
		}

		return contracts;
	}

	public List<Contract> findByClientId(Long clientId, ContractStatus status) throws SQLException {
		return findByFilter("client_id", clientId, status);
	}

	public List<Contract> findByFreelancerId(Long freelancerId, ContractStatus status) throws SQLException {
		return findByFilter("freelancer_id", freelancerId, status);
	}

	public Contract save(Contract contract) throws SQLException {
		String query = "insert into contracts (source_type, source_id, client_id, freelancer_id, agreed_price, status) " +
				"values (?, ?, ?, ?, ?, ?)";

		Connection connection = getConnection();
		try (PreparedStatement statement = connection.prepareStatement(query, Statement.RETURN_GENERATED_KEYS)) {
			statement.setString(1, contract.getSourceType().toString());
			statement.setLong(2, contract.getSourceId());
			statement.setLong(3, contract.getClientId());
			statement.setLong(4, contract.getFreelancerId());
			statement.setBigDecimal(5, contract.getAgreedPrice());
			statement.setString(6, contract.getStatus().toString());

			int rowsAffected = statement.executeUpdate();
			if (rowsAffected == 0) {
				throw new ContractCreationException("Creating contract failed, no rows affected");
			}

			try (ResultSet generatedKeys = statement.getGeneratedKeys()) {
				if (generatedKeys.next()) {
					contract.setId(generatedKeys.getLong(1));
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

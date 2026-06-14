package com.golancer.dao;

import com.golancer.data.enums.ContractStatus;
import com.golancer.data.model.Contract;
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
public class ContractDao {

	private final DataSource dataSource;

	public List<Contract> findAll() throws SQLException {
		List<Contract> contracts = new ArrayList<>();
		String query = "select * from contracts";

		try (Connection connection = dataSource.getConnection();
			 Statement statement = connection.createStatement();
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
		}

		return contracts;
	}

}

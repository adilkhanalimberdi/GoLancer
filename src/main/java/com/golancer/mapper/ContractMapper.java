package com.golancer.mapper;

import com.golancer.data.enums.ContractStatus;
import com.golancer.data.model.Contract;
import org.springframework.stereotype.Component;

import java.sql.ResultSet;
import java.sql.SQLException;

@Component
public class ContractMapper {

	public Contract toEntity(ResultSet resultSet) throws SQLException {
		return Contract.builder()
				.id(resultSet.getLong("id"))
				.applicationId(resultSet.getLong(("application_id")))
				.orderId(resultSet.getLong("order_id"))
				.agreedPrice(resultSet.getBigDecimal("agreed_price"))
				.status(ContractStatus.valueOf(resultSet.getString("status")))
				.createAt(resultSet.getTimestamp("create_at"))
				.build();
	}

}

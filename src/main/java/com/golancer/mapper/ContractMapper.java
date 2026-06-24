package com.golancer.mapper;

import com.golancer.data.enums.SourceType;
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
				.sourceType(SourceType.valueOf(resultSet.getString("source_type")))
				.sourceId(resultSet.getLong("source_id"))
				.clientId(resultSet.getLong("client_id"))
				.freelancerId(resultSet.getLong("freelancer_id"))
				.agreedPrice(resultSet.getBigDecimal("agreed_price"))
				.status(ContractStatus.valueOf(resultSet.getString("status")))
				.createdAt(resultSet.getTimestamp("created_at"))
				.build();
	}

}

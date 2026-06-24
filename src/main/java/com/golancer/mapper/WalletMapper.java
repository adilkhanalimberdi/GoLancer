package com.golancer.mapper;

import com.golancer.data.model.Wallet;
import org.springframework.stereotype.Component;

import java.sql.ResultSet;
import java.sql.SQLException;

@Component
public class WalletMapper {

	public Wallet toEntity(ResultSet resultSet) throws SQLException {
		return Wallet.builder()
				.id(resultSet.getLong("id"))
				.userId(resultSet.getObject("user_id", Long.class))
				.cardNumber(resultSet.getString("card_number"))
				.balance(resultSet.getBigDecimal("balance"))
				.createdAt(resultSet.getTimestamp("created_at"))
				.build();
	}

}

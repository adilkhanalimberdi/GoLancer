package com.golancer.dao;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.datasource.DataSourceUtils;

import javax.sql.DataSource;
import java.sql.Connection;

@RequiredArgsConstructor
public abstract class BaseDao {

	protected final DataSource dataSource;

	protected Connection getConnection() {
		return DataSourceUtils.getConnection(dataSource);
	}

	protected void releaseConnection(Connection connection) {
		DataSourceUtils.releaseConnection(connection, dataSource);
	}

}

package com.golancer.database;

import java.sql.*;
import java.util.Map;
import java.util.Properties;
import java.util.concurrent.Executor;

public class PooledConnection implements Connection {

	private final Connection connection;
	private final CustomDataSource pool;
	private boolean closed = false;

	public PooledConnection(Connection connection, CustomDataSource pool) {
		this.connection = connection;
		this.pool = pool;
	}

	private void checkNotClosed() throws SQLException {
		if (closed) {
			throw new SQLException("Connection is closed");
		}
	}

	@Override
	public Statement createStatement() throws SQLException {
		checkNotClosed();
		return connection.createStatement();
	}

	@Override
	@SuppressWarnings("SqlSourceToSinkFlow")
	public PreparedStatement prepareStatement(String sql) throws SQLException {
		checkNotClosed();
		return connection.prepareStatement(sql);
	}

	@Override
	@SuppressWarnings("SqlSourceToSinkFlow")
	public CallableStatement prepareCall(String sql) throws SQLException {
		checkNotClosed();
		return connection.prepareCall(sql);
	}

	@Override
	@SuppressWarnings("SqlSourceToSinkFlow")
	public String nativeSQL(String sql) throws SQLException {
		checkNotClosed();
		return connection.nativeSQL(sql);
	}

	@Override
	public void setAutoCommit(boolean autoCommit) throws SQLException {
		checkNotClosed();
		connection.setAutoCommit(autoCommit);
	}

	@Override
	public boolean getAutoCommit() throws SQLException {
		checkNotClosed();
		return connection.getAutoCommit();
	}

	@Override
	public void commit() throws SQLException {
		checkNotClosed();
		connection.commit();
	}

	@Override
	public void rollback() throws SQLException {
		checkNotClosed();
		connection.rollback();
	}

	@Override
	public void close() throws SQLException {
		if (!closed) {
			closed = true;
			pool.releaseConnection(connection);
		}
	}

	@Override
	public boolean isClosed() throws SQLException {
		return closed;
	}

	@Override
	public DatabaseMetaData getMetaData() throws SQLException {
		checkNotClosed();
		return connection.getMetaData();
	}

	@Override
	public void setReadOnly(boolean readOnly) throws SQLException {
		checkNotClosed();
		connection.setReadOnly(readOnly);
	}

	@Override
	public boolean isReadOnly() throws SQLException {
		checkNotClosed();
		return connection.isReadOnly();
	}

	@Override
	public void setCatalog(String catalog) throws SQLException {
		checkNotClosed();
		connection.setCatalog(catalog);
	}

	@Override
	public String getCatalog() throws SQLException {
		checkNotClosed();
		return connection.getCatalog();
	}

	@Override
	public void setTransactionIsolation(int level) throws SQLException {
		checkNotClosed();
		connection.setTransactionIsolation(level);
	}

	@Override
	public int getTransactionIsolation() throws SQLException {
		checkNotClosed();
		return connection.getTransactionIsolation();
	}

	@Override
	public SQLWarning getWarnings() throws SQLException {
		checkNotClosed();
		return connection.getWarnings();
	}

	@Override
	public void clearWarnings() throws SQLException {
		checkNotClosed();
		connection.clearWarnings();
	}

	@Override
	public Statement createStatement(int resultSetType, int resultSetConcurrency) throws SQLException {
		checkNotClosed();
		return connection.createStatement(resultSetType, resultSetConcurrency);
	}

	@Override
	@SuppressWarnings("SqlSourceToSinkFlow")
	public PreparedStatement prepareStatement(String sql, int resultSetType, int resultSetConcurrency) throws SQLException {
		checkNotClosed();
		return connection.prepareStatement(sql, resultSetType, resultSetConcurrency);
	}

	@Override
	@SuppressWarnings("SqlSourceToSinkFlow")
	public CallableStatement prepareCall(String sql, int resultSetType, int resultSetConcurrency) throws SQLException {
		checkNotClosed();
		return connection.prepareCall(sql, resultSetType, resultSetConcurrency);
	}

	@Override
	public Map<String, Class<?>> getTypeMap() throws SQLException {
		checkNotClosed();
		return connection.getTypeMap();
	}

	@Override
	public void setTypeMap(Map<String, Class<?>> map) throws SQLException {
		checkNotClosed();
		connection.setTypeMap(map);
	}

	@Override
	public void setHoldability(int holdability) throws SQLException {
		checkNotClosed();
		connection.setHoldability(holdability);
	}

	@Override
	public int getHoldability() throws SQLException {
		checkNotClosed();
		return connection.getHoldability();
	}

	@Override
	public Savepoint setSavepoint() throws SQLException {
		checkNotClosed();
		return connection.setSavepoint();
	}

	@Override
	public Savepoint setSavepoint(String name) throws SQLException {
		checkNotClosed();
		return connection.setSavepoint(name);
	}

	@Override
	public void rollback(Savepoint savepoint) throws SQLException {
		checkNotClosed();
		connection.rollback(savepoint);
	}

	@Override
	public void releaseSavepoint(Savepoint savepoint) throws SQLException {
		checkNotClosed();
		connection.releaseSavepoint(savepoint);
	}

	@Override
	public Statement createStatement(int resultSetType, int resultSetConcurrency, int resultSetHoldability) throws SQLException {
		checkNotClosed();
		return connection.createStatement(resultSetType, resultSetConcurrency, resultSetHoldability);
	}

	@Override
	@SuppressWarnings("SqlSourceToSinkFlow")
	public PreparedStatement prepareStatement(String sql, int resultSetType, int resultSetConcurrency, int resultSetHoldability) throws SQLException {
		checkNotClosed();
		return connection.prepareStatement(sql, resultSetType, resultSetConcurrency, resultSetHoldability);
	}

	@Override
	@SuppressWarnings("SqlSourceToSinkFlow")
	public CallableStatement prepareCall(String sql, int resultSetType, int resultSetConcurrency, int resultSetHoldability) throws SQLException {
		checkNotClosed();
		return connection.prepareCall(sql, resultSetType, resultSetConcurrency, resultSetHoldability);
	}

	@Override
	@SuppressWarnings("SqlSourceToSinkFlow")
	public PreparedStatement prepareStatement(String sql, int autoGeneratedKeys) throws SQLException {
		checkNotClosed();
		return connection.prepareStatement(sql, autoGeneratedKeys);
	}

	@Override
	@SuppressWarnings("SqlSourceToSinkFlow")
	public PreparedStatement prepareStatement(String sql, int[] columnIndexes) throws SQLException {
		checkNotClosed();
		return connection.prepareStatement(sql, columnIndexes);
	}

	@Override
	@SuppressWarnings("SqlSourceToSinkFlow")
	public PreparedStatement prepareStatement(String sql, String[] columnNames) throws SQLException {
		checkNotClosed();
		return connection.prepareStatement(sql, columnNames);
	}

	@Override
	public Clob createClob() throws SQLException {
		checkNotClosed();
		return connection.createClob();
	}

	@Override
	public Blob createBlob() throws SQLException {
		checkNotClosed();
		return connection.createBlob();
	}

	@Override
	public NClob createNClob() throws SQLException {
		checkNotClosed();
		return connection.createNClob();
	}

	@Override
	public SQLXML createSQLXML() throws SQLException {
		checkNotClosed();
		return connection.createSQLXML();
	}

	@Override
	public boolean isValid(int timeout) throws SQLException {
		if (closed) {
			return false;
		}
		return connection.isValid(timeout);
	}

	@Override
	public void setClientInfo(String name, String value) throws SQLClientInfoException {
		connection.setClientInfo(name, value);
	}

	@Override
	public void setClientInfo(Properties properties) throws SQLClientInfoException {
		connection.setClientInfo(properties);
	}

	@Override
	public String getClientInfo(String name) throws SQLException {
		checkNotClosed();
		return connection.getClientInfo(name);
	}

	@Override
	public Properties getClientInfo() throws SQLException {
		checkNotClosed();
		return connection.getClientInfo();
	}

	@Override
	public Array createArrayOf(String typeName, Object[] elements) throws SQLException {
		checkNotClosed();
		return connection.createArrayOf(typeName, elements);
	}

	@Override
	public Struct createStruct(String typeName, Object[] attributes) throws SQLException {
		checkNotClosed();
		return connection.createStruct(typeName, attributes);
	}

	@Override
	public void setSchema(String schema) throws SQLException {
		checkNotClosed();
		connection.setSchema(schema);
	}

	@Override
	public String getSchema() throws SQLException {
		checkNotClosed();
		return connection.getSchema();
	}

	@Override
	public void abort(Executor executor) throws SQLException {
		closed = true;
		connection.abort(executor);
	}

	@Override
	public void setNetworkTimeout(Executor executor, int milliseconds) throws SQLException {
		checkNotClosed();
		connection.setNetworkTimeout(executor, milliseconds);
	}

	@Override
	public int getNetworkTimeout() throws SQLException {
		checkNotClosed();
		return connection.getNetworkTimeout();
	}

	@Override
	public <T> T unwrap(Class<T> iface) throws SQLException {
		if (iface.isInstance(this)) {
			return iface.cast(this);
		}
		return connection.unwrap(iface);
	}

	@Override
	public boolean isWrapperFor(Class<?> iface) throws SQLException {
		return iface.isInstance(this) || connection.isWrapperFor(iface);
	}
}

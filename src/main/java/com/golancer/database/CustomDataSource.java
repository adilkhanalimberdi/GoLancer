package com.golancer.database;

import com.golancer.exception.ConnectionPoolException;

import javax.sql.DataSource;
import java.io.PrintWriter;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.SQLFeatureNotSupportedException;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.logging.Logger;

public class CustomDataSource implements DataSource {

	private final static int MAX_POOL_SIZE = 20;

//	private static volatile CustomDataSource instance;

	private final BlockingQueue<Connection> pool;
	private final String url;
	private final String username;
	private final String password;

	static {
		try {
			Class.forName("org.postgresql.Driver");
		} catch (ClassNotFoundException e) {
			throw new ExceptionInInitializerError(e);
		}
	}

	public CustomDataSource(String url, String username, String password) {
		this.url = url;
		this.username = username;
		this.password = password;
		this.pool = new LinkedBlockingQueue<>(MAX_POOL_SIZE);

		for (int i = 0; i < MAX_POOL_SIZE; i++) {
			boolean added = pool.offer(createConnection());
			if (!added) {
				throw new ConnectionPoolException("Failed to initialize connection pool: capacity exceeded");
			}
		}
	}

//	public static CustomDataSource getInstance(String url, String username, String password) {
//		if (instance == null) {
//			synchronized (CustomDataSource.class) {
//				if (instance == null) {
//					instance = new CustomDataSource(url, username, password);
//				}
//			}
//		}
//		return instance;
//	}

	private Connection createConnection() {
		try {
			return DriverManager.getConnection(url, username, password);
		} catch (SQLException ex) {
			throw new ConnectionPoolException("Failed to create connection", ex);
		}
	}

	@Override
	public Connection getConnection() throws SQLException {
		Connection connection;

		try {
			connection = pool.take();
		} catch (InterruptedException ex) {
			Thread.currentThread().interrupt();
			throw new ConnectionPoolException("Interrupted while waiting for a connection", ex);
		}

		if (connection.isClosed()) {
			connection = createConnection();
		}

		return new PooledConnection(connection, this);
	}

	public void releaseConnection(Connection connection) {
		boolean released = pool.offer(connection);
		if (!released) {
			closeQuietly(connection);
		}
	}

	private void closeQuietly(Connection connection) {
		try {
			connection.close();
		} catch (SQLException ignored) {
		}
	}

	@Override
	public Connection getConnection(String username, String password) throws SQLException {
		return getConnection();
	}

	@Override
	public PrintWriter getLogWriter() throws SQLException {
		throw new UnsupportedOperationException("Logging is not supported by this DataSource");
	}

	@Override
	public void setLogWriter(PrintWriter out) throws SQLException {
		throw new UnsupportedOperationException("Logging is not supported by this DataSource");
	}

	@Override
	public void setLoginTimeout(int seconds) throws SQLException {
		throw new UnsupportedOperationException("Login timeout is not supported by this DataSource");
	}

	@Override
	public int getLoginTimeout() throws SQLException {
		return 0;
	}

	@Override
	public Logger getParentLogger() throws SQLFeatureNotSupportedException {
		throw new SQLFeatureNotSupportedException("Parent logger is not supported by this DataSource");
	}

	@Override
	public <T> T unwrap(Class<T> iface) throws SQLException {
		if (iface.isInstance(this)) {
			return iface.cast(this);
		}
		throw new SQLException("Cannot unwrap to " + iface.getName());
	}

	@Override
	public boolean isWrapperFor(Class<?> iface) throws SQLException {
		return iface.isInstance(this);
	}
}

package com.golancer.dao;

import com.golancer.database.CustomDataSource;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

@Testcontainers
public abstract class BaseDaoTest {

	@Container
	static final PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine")
			.withDatabaseName("testdb")
			.withUsername("test")
			.withPassword("test");

	protected static DataSource dataSource;

	@BeforeAll
	static void initDataSource() {
		dataSource = CustomDataSource.getInstance(
				postgres.getJdbcUrl(),
				postgres.getUsername(),
				postgres.getPassword()
		);

		Flyway.configure()
				.dataSource(dataSource)
				.locations("classpath:db/migration")
				.load()
				.migrate();
	}

	@BeforeEach
	void cleanDatabase() throws SQLException {
		try (Connection conn = dataSource.getConnection();
			 Statement stmt = conn.createStatement()) {
			stmt.execute("""
                TRUNCATE TABLE
                    contracts,
                    offer_orders,
                    job_applications,
                    freelance_offers,
                    client_jobs,
                    wallets,
                    users
                RESTART IDENTITY CASCADE
            """);
		}
	}
}
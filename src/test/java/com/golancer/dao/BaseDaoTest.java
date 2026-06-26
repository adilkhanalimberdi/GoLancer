package com.golancer.dao;

import com.golancer.database.CustomDataSource;
import io.github.cdimascio.dotenv.Dotenv;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeEach;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

public abstract class BaseDaoTest {

	protected static final DataSource dataSource;

	static {
		Dotenv dotenv = Dotenv.load();

		String url = dotenv.get("TEST_DB_URL");
		String username = dotenv.get("TEST_DB_USER");
		String password = dotenv.get("TEST_DB_PASS");

		dataSource = new CustomDataSource(url, username, password);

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
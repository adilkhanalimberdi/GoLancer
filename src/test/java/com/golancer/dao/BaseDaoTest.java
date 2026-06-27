package com.golancer.dao;

import com.golancer.database.CustomDataSource;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeEach;

import javax.sql.DataSource;
import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Properties;

public abstract class BaseDaoTest {

	protected static final DataSource dataSource;

	static {
		Properties props = new Properties();

		try (InputStream is = BaseDaoTest.class
				.getClassLoader()
				.getResourceAsStream("database.properties")) {
			props.load(is);
		} catch (IOException e) {
			throw new RuntimeException(e);
		}

		dataSource = new CustomDataSource(
				props.getProperty("test.db.url"),
				props.getProperty("test.db.user"),
				props.getProperty("test.db.pass")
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
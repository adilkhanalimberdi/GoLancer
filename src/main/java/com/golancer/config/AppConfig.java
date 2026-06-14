package com.golancer.config;

import io.github.cdimascio.dotenv.Dotenv;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.support.PropertySourcesPlaceholderConfigurer;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

import javax.sql.DataSource;

@Configuration
public class AppConfig {

	@Bean
	public Dotenv dotenv() {
		return Dotenv.load();
	}

	@Bean
	public DataSource dataSource() {
		DriverManagerDataSource source = new DriverManagerDataSource();
		Dotenv dotenv = dotenv();

		source.setDriverClassName("org.postgresql.Driver");
		source.setUrl(dotenv.get("DB_URL"));
		source.setUsername(dotenv.get("DB_USER"));
		source.setPassword(dotenv.get("DB_PASS"));

		return source;
	}

	@Bean
	public static PropertySourcesPlaceholderConfigurer propertySourcesPlaceholderConfigurer() {
		return new PropertySourcesPlaceholderConfigurer();
	}

}

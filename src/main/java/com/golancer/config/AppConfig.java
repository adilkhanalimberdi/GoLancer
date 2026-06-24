package com.golancer.config;

import com.golancer.database.CustomDataSource;
import com.golancer.service.CustomUserDetailsService;
import io.github.cdimascio.dotenv.Dotenv;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.support.PropertySourcesPlaceholderConfigurer;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.EnableTransactionManagement;

import javax.sql.DataSource;

@Configuration
@EnableTransactionManagement
public class AppConfig {

	@Bean
	public Dotenv dotenv() {
		return Dotenv.load();
	}

	@Bean
	public PasswordEncoder passwordEncoder() {
		return new BCryptPasswordEncoder();
	}

	@Bean
	public AuthenticationProvider authenticationProvider(
			CustomUserDetailsService userDetailsService,
			PasswordEncoder passwordEncoder
	) {
		DaoAuthenticationProvider authenticationProvider = new DaoAuthenticationProvider(userDetailsService);
		authenticationProvider.setPasswordEncoder(passwordEncoder);
		return authenticationProvider;
	}

	@Bean
	public DataSource dataSource() {
		Dotenv dotenv = dotenv();

		return CustomDataSource.getInstance(
				dotenv.get("DB_URL"),
				dotenv.get("DB_USER"),
				dotenv.get("DB_PASS")
		);

//		DriverManagerDataSource source = new DriverManagerDataSource();
//
//		source.setDriverClassName("org.postgresql.Driver");
//		source.setUrl(dotenv.get("DB_URL"));
//		source.setUsername(dotenv.get("DB_USER"));
//		source.setPassword(dotenv.get("DB_PASS"));
//
//		return source;
	}

	@Bean
	public PlatformTransactionManager transactionManager(DataSource dataSource) {
		return new DataSourceTransactionManager(dataSource);
	}

	@Bean
	public static PropertySourcesPlaceholderConfigurer propertySourcesPlaceholderConfigurer() {
		return new PropertySourcesPlaceholderConfigurer();
	}

}

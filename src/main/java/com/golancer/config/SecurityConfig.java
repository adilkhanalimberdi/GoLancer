package com.golancer.config;

import com.golancer.service.CustomUserDetailsService;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
@RequiredArgsConstructor
public class SecurityConfig {

	private final CustomUserDetailsService userDetailsService;

	@Bean
	public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
		return http
				.authorizeHttpRequests(auth -> auth

						.requestMatchers(
								"/",
								"/login",
								"/register",
								"/css/**",
								"/js/**",
								"/images/**"
						).permitAll()

						.requestMatchers(
								"/jobs",
								"/services/new"
						).hasRole("FREELANCER")

						.requestMatchers(
								"/services/**",
								"/jobs/new"
						).hasRole("CLIENT")

						.requestMatchers("/admin/**")
						.hasRole("ADMIN")

						.anyRequest().authenticated()
				)
				.formLogin(form -> form
						.loginPage("/login")
						.loginProcessingUrl("/login")
						.successHandler(new CustomSuccessHandler())
						.permitAll()
				)
				.logout(logout -> logout
						.logoutUrl("/logout")
						.logoutSuccessUrl("/login?logout")
				)
				.build();
	}

}

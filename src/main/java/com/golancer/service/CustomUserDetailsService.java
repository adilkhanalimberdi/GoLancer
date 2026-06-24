package com.golancer.service;

import com.golancer.data.model.CustomUserDetails;
import com.golancer.data.model.User;
import com.golancer.exception.user.UserNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class CustomUserDetailsService implements UserDetailsService {

	private final UserService userService;

	@Override
	public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
		User user;

		log.info("login attempt with email: {}", email);

		try {
			user = userService.getUserByEmail(email);
			log.info("user found: {}", user);
		} catch (UserNotFoundException ex) {
			throw new UsernameNotFoundException("User with email " + email + " not found");
		}

		return new CustomUserDetails(user);
	}

}

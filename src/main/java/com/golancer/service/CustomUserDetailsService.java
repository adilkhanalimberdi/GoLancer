package com.golancer.service;

import com.golancer.dao.UserDao;
import com.golancer.data.model.User;
import com.golancer.exception.user.UserNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.sql.SQLException;

@Service
@RequiredArgsConstructor
public class CustomUserDetailsService implements UserDetailsService {

	private final UserDao userDao;

	@Override
	public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
		try {
			User user = userDao.findByEmail(email);

			if (user == null || user.getId() == null) {
				throw new UsernameNotFoundException("User not found");
			}

			return org.springframework.security.core.userdetails.User
					.withUsername(user.getEmail())
					.password(user.getPassword())
					.roles(user.getRole().name())
					.build();
		} catch (SQLException e) {
			throw new UserNotFoundException("User with email " + email + " not found");
		}
	}

}

package com.golancer.service;

import com.golancer.dao.UserDao;
import com.golancer.data.model.User;
import com.golancer.dto.user.UserCreateDto;
import com.golancer.dto.user.UserUpdateDto;
import com.golancer.exception.DatabaseException;
import com.golancer.exception.user.UserAlreadyExistsException;
import com.golancer.exception.user.UserCreationException;
import com.golancer.exception.user.UserNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.SQLException;
import java.util.List;

@Service
@RequiredArgsConstructor
public class UserService {

	private final UserDao userDao;

	private final PasswordEncoder passwordEncoder;

	public User getUser(Long id) {
		try {
			User user = userDao.findById(id);

			if (user == null) {
				throw new UserNotFoundException("User with id " + id + " not found");
			}

			return user;
		} catch (SQLException ex) {
			throw new DatabaseException("Failed to retrieve user", ex);
		}
	}

	public User getUserByEmail(String email) {
		try {
			User user = userDao.findByEmail(email);

			if (user == null) {
				throw new UserNotFoundException("User with email " + email + " not found");
			}

			return user;
		} catch (SQLException ex) {
			throw new DatabaseException("Failed to retrieve user by email " + email, ex);
		}
	}

	public List<User> getAllUsers() {
		try {
			return userDao.findAll();
		} catch (SQLException ex) {
			throw new DatabaseException("Failed to retrieve all users", ex);
		}
	}

	public List<User> getAllUsersExcept(User user) {
		try {
			List<User> users = userDao.findAll();
			users = users.stream()
					.filter(u -> !u.getEmail().equals(user.getEmail()))
					.toList();

			return users;
		} catch (SQLException ex) {
			throw new DatabaseException("Failed to retrieve users", ex);
		}
	}

	public void banUser(Long id) {
		try {
			userDao.banUser(id);
		} catch (SQLException ex) {
			throw new DatabaseException("Failed to ban user", ex);
		}
	}

	public void unbanUser(Long id) {
		try {
			userDao.unbanUser(id);
		} catch (SQLException ex) {
			throw new DatabaseException("Failed to unban user", ex);
		}
	}

	@Transactional(rollbackFor = Exception.class)
	public User createUser(UserCreateDto dto) {
		User user = User.builder()
				.name(dto.getName())
				.email(dto.getEmail())
				.password(passwordEncoder.encode(dto.getPassword()))
				.role(dto.getRole())
				.preferredLanguage(dto.getPreferredLanguage())
				.isActive(true)
				.build();

		try {
			User createdUser = userDao.save(user);

			if (createdUser == null || createdUser.getId() == null) {
				throw new UserCreationException("Creating user failed");
			}

			return createdUser;
		} catch (SQLException ex) {
			if ("23505".equals(ex.getSQLState())) {
				throw new UserAlreadyExistsException("User with email " + dto.getEmail() + " already exists");
			}
			throw new DatabaseException("Failed to create user due to database error", ex);
		}
	}

	@Transactional(rollbackFor = Exception.class)
	public User updateUser(Long id, UserUpdateDto dto) {
		User user = getUser(id);
		user.setName(dto.name());
		user.setEmail(dto.email());
		user.setPassword(passwordEncoder.encode(dto.password()));
		user.setRole(dto.role());
		user.setPreferredLanguage(dto.preferredLanguage());
		user.setIsActive(dto.isActive());

		try {
			return userDao.update(user);
		} catch (SQLException ex) {
			throw new DatabaseException("Failed to update user with id " + id, ex);
		}
	}

	public void deleteUser(Long id) {
		try {
			userDao.delete(id);
		} catch (SQLException ex) {
			throw new DatabaseException("Failed to delete user", ex);
		}
	}

}

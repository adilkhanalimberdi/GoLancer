package com.golancer.service;

import com.golancer.dao.UserDao;
import com.golancer.data.model.CustomUserDetails;
import com.golancer.data.model.PageResult;
import com.golancer.data.model.User;
import com.golancer.data.model.Wallet;
import com.golancer.dto.user.*;
import com.golancer.exception.user.PasswordMismatchException;
import com.golancer.exception.DatabaseException;
import com.golancer.exception.user.UserAlreadyExistsException;
import com.golancer.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.SQLException;
import java.util.List;

@Service
@RequiredArgsConstructor
public class UserService {

	private final UserDao userDao;
	private final UserMapper userMapper;
	private final PasswordEncoder passwordEncoder;
	private final WalletService walletService;

	private final static int PAGE_SIZE = 10;

	public User getUser(Long id) {
		try {
			return userDao.findById(id);
		} catch (SQLException ex) {
			throw new DatabaseException("Failed to retrieve user", ex);
		}
	}

	public UserPreviewDto getUserProfile(Long id) {
		return userMapper.toUserPreviewDto(getUser(id));
	}

	public User getUserByEmail(String email) {
		try {
			return userDao.findByEmail(email);
		} catch (SQLException ex) {
			throw new DatabaseException("Failed to retrieve user by email " + email, ex);
		}
	}

	public PageResult<User> getAllUsersExceptPaged(Long excludedUserId, int pageIndex) {
		try {
			long totalElements = userDao.countExcept(excludedUserId);

			PageResult.PageMeta meta = PageResult.calculate(totalElements, pageIndex, PAGE_SIZE);

			List<User> content = userDao.findAllExceptPaged(excludedUserId, PAGE_SIZE, meta.offset());
			return new PageResult<>(content, meta.safePage(), meta.totalPages(), totalElements, PAGE_SIZE);
		} catch (SQLException ex) {
			throw new DatabaseException("Failed to retrieve users except with id " + excludedUserId, ex);
		}
	}

	public void banUser(Long userId) {
		try {
			userDao.updateIsActive(userId, false);
		} catch (SQLException ex) {
			throw new DatabaseException("Failed to ban user", ex);
		}
	}

	public void unbanUser(Long userId) {
		try {
			userDao.updateIsActive(userId, true);
		} catch (SQLException ex) {
			throw new DatabaseException("Failed to unban user", ex);
		}
	}

	@Transactional(rollbackFor = Exception.class)
	public void updateProfile(Long userId, UserProfileUpdateDto dto) {
		User user = getUser(userId);

		user.setName(dto.name());
		user.setEmail(dto.email());
		user.setPreferredLanguage(dto.preferredLanguage());

		try {
			userDao.update(user);
			updateAuthentication(user);
		} catch (SQLException ex) {
			throw new DatabaseException("Failed to update user", ex);
		}
	}

	@Transactional(rollbackFor = Exception.class)
	public void changePassword(Long userId, UserPasswordChangeDto dto) {
		User user = getUser(userId);

		if (!passwordEncoder.matches(dto.oldPassword(), user.getPassword())) {
			throw new PasswordMismatchException("Current password is incorrect");
		}

		if (dto.oldPassword().equals(dto.newPassword())) {
			throw new IllegalArgumentException("New password must be different");
		}

		user.setPassword(passwordEncoder.encode(dto.newPassword()));

		try {
			userDao.update(user);
			updateAuthentication(user);
		} catch (SQLException ex) {
			throw new DatabaseException("Failed to update password", ex);
		}
	}

	public void updateAuthentication(User user) {
		CustomUserDetails newUserDetails = new CustomUserDetails(user);

		Authentication authentication =
				SecurityContextHolder.getContext().getAuthentication();

		Authentication newAuthentication =
				new UsernamePasswordAuthenticationToken(
						newUserDetails,
						authentication.getCredentials(),
						authentication.getAuthorities()
				);

		SecurityContextHolder.getContext().setAuthentication(newAuthentication);
	}

	@Transactional(rollbackFor = Exception.class)
	public void createUser(UserCreateDto dto) {
		User user = User.builder()
				.name(dto.getName())
				.email(dto.getEmail())
				.password(passwordEncoder.encode(dto.getPassword()))
				.role(dto.getRole())
				.preferredLanguage(dto.getPreferredLanguage())
				.isActive(true)
				.build();

		try {
			userDao.save(user);
		} catch (SQLException ex) {
			if ("23505".equals(ex.getSQLState())) {
				throw new UserAlreadyExistsException("User with email " + dto.getEmail() + " already exists");
			}
			throw new DatabaseException("Failed to create user due to database error", ex);
		}
	}

	@Transactional(rollbackFor = Exception.class)
	public void deleteUser(String password, CustomUserDetails userDetails) {
		if (!passwordEncoder.matches(password, userDetails.getPassword())) {
			throw new IllegalArgumentException("Current password is incorrect");
		}

		Wallet wallet = walletService.getWalletOrThrow(userDetails.getId());
		walletService.assignWalletToUser(wallet, null);

		banUser(userDetails.getId());
	}

}

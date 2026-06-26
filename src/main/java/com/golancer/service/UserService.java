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
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.SQLException;
import java.util.List;

/**
 * Service class responsible for managing user accounts, profiles, authentication context updates,
 * password management, administrative actions (ban/unban), and paginated data fetching.
 * Service layer component handling operational logic for User management.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class UserService {

	private final UserDao userDao;
	private final UserMapper userMapper;
	private final PasswordEncoder passwordEncoder;
	private final WalletService walletService;

	private final static int PAGE_SIZE = 10;

	/**
	 * Retrieves a system user by their unique identifier.
	 *
	 * @param id the unique ID of the user
	 * @return the found {@link User} entity
	 * @throws DatabaseException if a database access error occurs during fetching
	 */
	public User getUser(Long id) {
		try {
			return userDao.findById(id);
		} catch (SQLException ex) {
			log.error("Database error while retrieving user by Id: {}", id, ex);
			throw new DatabaseException("Failed to retrieve user", ex);
		}
	}

	/**
	 * Obtains user data optimized for profiles as a Data Transfer Object.
	 *
	 * @param id the unique ID of the user
	 * @return a {@link UserPreviewDto} containing profile information
	 */
	public UserPreviewDto getUserProfile(Long id) {
		return userMapper.toUserPreviewDto(getUser(id));
	}

	/**
	 * Looks up a user entity in the database using their unique email address.
	 *
	 * @param email the email string of the user
	 * @return the matched {@link User} entity
	 * @throws DatabaseException if a database access error occurs during lookup
	 */
	public User getUserByEmail(String email) {
		try {
			return userDao.findByEmail(email);
		} catch (SQLException ex) {
			log.error("Database error while retrieving user by email: {}", email, ex);
			throw new DatabaseException("Failed to retrieve user by email " + email, ex);
		}
	}

	/**
	 * Fetches a paginated result list of users excluding a particular user (e.g., the current administrator).
	 *
	 * @param excludedUserId the ID of the user to omit from results
	 * @param pageIndex      the index of the requested data page
	 * @return a {@link PageResult} containing the list of users and safe metadata indicators
	 * @throws DatabaseException if data calculation or database fetching fails
	 */
	public PageResult<User> getAllUsersExceptPaged(Long excludedUserId, int pageIndex) {
		try {
			long totalElements = userDao.countExcept(excludedUserId);

			PageResult.PageMeta meta = PageResult.calculate(totalElements, pageIndex, PAGE_SIZE);

			List<User> content = userDao.findAllExceptPaged(excludedUserId, PAGE_SIZE, meta.offset());
			return new PageResult<>(content, meta.safePage(), meta.totalPages(), totalElements, PAGE_SIZE);
		} catch (SQLException ex) {
			log.error("Database error while retrieving paged users excluding Id: {}", excludedUserId, ex);
			throw new DatabaseException("Failed to retrieve users except with id " + excludedUserId, ex);
		}
	}

	/**
	 * Suspends a user account by flipping their active status marker to false.
	 *
	 * @param userId the unique ID of the target user
	 * @throws DatabaseException if the database update fails
	 */
	public void banUser(Long userId) {
		try {
			userDao.updateIsActive(userId, false);
			log.info("User with Id {} has been successfully banned", userId);
		} catch (SQLException ex) {
			log.error("Database error while banning user with Id: {}", userId, ex);
			throw new DatabaseException("Failed to ban user", ex);
		}
	}

	/**
	 * Activates or restores a suspended user account by flipping their active marker to true.
	 *
	 * @param userId the unique ID of the target user
	 * @throws DatabaseException if the database update fails
	 */
	public void unbanUser(Long userId) {
		try {
			userDao.updateIsActive(userId, true);
			log.info("User with Id {} has been successfully unbanned", userId);
		} catch (SQLException ex) {
			log.error("Database error while unbanning user with Id: {}", userId, ex);
			throw new DatabaseException("Failed to unban user", ex);
		}
	}

	/**
	 * Updates profile textual information for a user and reflects the modifications into Spring Security session context.
	 *
	 * @param userId the ID of the user updating their profile
	 * @param dto    the data transfer object containing new profile values
	 * @throws DatabaseException if profile statement persistence fails
	 */
	@Transactional(rollbackFor = Exception.class)
	public void updateProfile(Long userId, UserProfileUpdateDto dto) {
		User user = getUser(userId);

		user.setName(dto.name());
		user.setEmail(dto.email());
		user.setPreferredLanguage(dto.preferredLanguage());

		try {
			userDao.update(user);
			updateAuthentication(user);
			log.info("Profile information updated successfully for user Id: {}", userId);
		} catch (SQLException ex) {
			log.error("Database error while executing profile information update for user Id: {}", userId, ex);
			throw new DatabaseException("Failed to update user", ex);
		}
	}

	/**
	 * Modifies the user credentials after checking confirmation constraints and hashes the incoming password string.
	 *
	 * @param userId the target user ID modifying credentials
	 * @param dto    the payload holding old and new passwords
	 * @throws PasswordMismatchException if current password parameter does not match the hashed persistent mirror
	 * @throws IllegalArgumentException  if identical passwords are submitted
	 * @throws DatabaseException          if execution failure occurs within transaction bounds
	 */
	@Transactional(rollbackFor = Exception.class)
	public void changePassword(Long userId, UserPasswordChangeDto dto) {
		User user = getUser(userId);

		if (!passwordEncoder.matches(dto.oldPassword(), user.getPassword())) {
			log.warn("Password change aborted: verification mismatch for user Id {}", userId);
			throw new PasswordMismatchException("Current password is incorrect");
		}

		if (dto.oldPassword().equals(dto.newPassword())) {
			log.warn("Password change aborted: identical old and new tokens provided by user Id {}", userId);
			throw new IllegalArgumentException("New password must be different");
		}

		user.setPassword(passwordEncoder.encode(dto.newPassword()));

		try {
			userDao.update(user);
			updateAuthentication(user);
			log.info("Credentials changed and re-authenticated successfully for user Id: {}", userId);
		} catch (SQLException ex) {
			log.error("Database error during credential update sequence for user Id: {}", userId, ex);
			throw new DatabaseException("Failed to update password", ex);
		}
	}

	/**
	 * Programmatically pushes an updated Principal into the running Spring Security Context thread.
	 *
	 * @param user the updated operational target entity
	 */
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
		log.debug("Spring Security Context principal updated for user identity email: {}", user.getEmail());
	}

	/**
	 * Saves a newly created user identity into persistent storage and evaluates constraint violations.
	 *
	 * @param dto registration configurations transfer object
	 * @throws UserAlreadyExistsException if target email key constraint triggers state 23505
	 * @throws DatabaseException           if global statement execution fails
	 */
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
			log.info("New user successfully registered with email: {}, assigned role: {}", dto.getEmail(), dto.getRole());
		} catch (SQLException ex) {
			if ("23505".equals(ex.getSQLState())) {
				log.warn("Registration rejected: user conflict with unique key email: {}", dto.getEmail());
				throw new UserAlreadyExistsException("User with email " + dto.getEmail() + " already exists");
			}
			log.error("Database error encountered during new user record insertion: {}", dto.getEmail(), ex);
			throw new DatabaseException("Failed to create user due to database error", ex);
		}
	}

	/**
	 * Completely dissociates a user account, detaches financial wallets, and locks account statuses.
	 *
	 * @param password    the safety validation verification string
	 * @param userDetails the credentials identity frame
	 * @throws IllegalArgumentException if password confirmations fail to cross-validate
	 */
	@Transactional(rollbackFor = Exception.class)
	public void deleteUser(String password, CustomUserDetails userDetails) {
		if (!passwordEncoder.matches(password, userDetails.getPassword())) {
			log.warn("Self-deletion rejected: wrong password input for user ID {}", userDetails.getId());
			throw new IllegalArgumentException("Current password is incorrect");
		}

		Wallet wallet = walletService.getWalletOrThrow(userDetails.getId());
		walletService.assignWalletToUser(wallet, null);

		banUser(userDetails.getId());
		log.info("User account with Id {} has decoupled their wallet and requested logical self-deletion", userDetails.getId());
	}

}

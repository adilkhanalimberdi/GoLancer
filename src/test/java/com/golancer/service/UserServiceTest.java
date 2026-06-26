package com.golancer.service;

import com.golancer.dao.UserDao;
import com.golancer.data.enums.Language;
import com.golancer.data.enums.UserRole;
import com.golancer.data.model.CustomUserDetails;
import com.golancer.data.model.PageResult;
import com.golancer.data.model.User;
import com.golancer.data.model.Wallet;
import com.golancer.dto.user.UserCreateDto;
import com.golancer.dto.user.UserPasswordChangeDto;
import com.golancer.dto.user.UserPreviewDto;
import com.golancer.dto.user.UserProfileUpdateDto;
import com.golancer.exception.DatabaseException;
import com.golancer.exception.user.PasswordMismatchException;
import com.golancer.exception.user.UserAlreadyExistsException;
import com.golancer.exception.user.UserNotFoundException;
import com.golancer.mapper.UserMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.sql.SQLException;
import java.util.List;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

	@Mock
	private UserDao userDao;

	@Mock
	private WalletService walletService;

	@Mock
	private PasswordEncoder passwordEncoder;

	@Spy
	private UserMapper userMapper = new UserMapper();

	@InjectMocks
	private UserService userService;

	private User testUser;
	private CustomUserDetails testUserDetails;

	@BeforeEach
	void setUp() {
		testUser = User.builder()
				.id(1L)
				.name("Adilkhan")
				.email("adil@test.com")
				.password("hashedPassword")
				.role(UserRole.CLIENT)
				.preferredLanguage(Language.EN)
				.isActive(true)
				.build();

		testUserDetails = new CustomUserDetails(testUser);
	}

	@Test
	void getUser_whenUserExists_returnsUser() throws SQLException {
		when(userDao.findById(1L)).thenReturn(testUser);

		User result = userService.getUser(1L);

		assertThat(result.getId()).isEqualTo(1L);
		assertThat(result.getEmail()).isEqualTo("adil@test.com");
	}

	@Test
	void getUserByEmail_whenUserExists_returnsUser() throws SQLException {
		when(userDao.findByEmail("adil@test.com")).thenReturn(testUser);

		User result = userService.getUserByEmail("adil@test.com");

		assertThat(result.getEmail()).isEqualTo("adil@test.com");
	}

	@Test
	void getUser_whenUserNotFound_throwsUserNotFoundException() throws SQLException {
		when(userDao.findById(1L)).thenThrow(new UserNotFoundException("not found"));

		assertThatThrownBy(() -> userService.getUser(1L))
				.isInstanceOf(UserNotFoundException.class);
	}

	@Test
	void getUserByEmail_whenNotFound_throwsUserNotFoundException() throws SQLException {
		when(userDao.findByEmail("adil@test.com"))
				.thenThrow(new UserNotFoundException("not found"));

		assertThatThrownBy(() -> userService.getUserByEmail("adil@test.com"))
				.isInstanceOf(UserNotFoundException.class);
	}

	@Test
	void getUser_whenDaoThrows_throwsDatabaseException() throws SQLException {
		when(userDao.findById(1L)).thenThrow(new SQLException("db error"));

		assertThatThrownBy(() -> userService.getUser(1L))
				.isInstanceOf(DatabaseException.class);
	}

	@Test
	void getUserProfile_whenUserExists_returnsUserPreviewDto() throws SQLException {
		when(userDao.findById(1L)).thenReturn(testUser);

		UserPreviewDto result = userService.getUserProfile(1L);

		assertThat(result.id()).isEqualTo(1L);
		assertThat(result.name()).isEqualTo("Adilkhan");
		assertThat(result.email()).isEqualTo("adil@test.com");
		assertThat(result.role()).isEqualTo(UserRole.CLIENT);
	}

	@Test
	void banUser_whenUserExists_callsUpdateIsActiveWithFalse() throws SQLException {
		userService.banUser(1L);

		verify(userDao).updateIsActive(1L, false);
	}

	@Test
	void banUser_whenDaoThrows_throwsDatabaseException() throws SQLException {
		doThrow(new SQLException()).when(userDao).updateIsActive(1L, false);

		assertThatThrownBy(() -> userService.banUser(1L))
				.isInstanceOf(DatabaseException.class);
	}

	@Test
	void unbanUser_whenUserExists_callsUpdateIsActiveWithTrue() throws SQLException {
		userService.unbanUser(1L);

		verify(userDao).updateIsActive(1L, true);
	}

	@Test
	void getUserByEmail_whenDaoThrows_throwsDatabaseException() throws SQLException {
		when(userDao.findByEmail("adil@test.com")).thenThrow(new SQLException());

		assertThatThrownBy(() -> userService.getUserByEmail("adil@test.com"))
				.isInstanceOf(DatabaseException.class);
	}

	@Test
	void getAllUsersExceptPaged_whenUsersExist_returnsPageResult() throws SQLException {
		when(userDao.countExcept(1L)).thenReturn(15L);
		when(userDao.findAllExceptPaged(eq(1L), eq(10), anyLong()))
				.thenReturn(List.of(testUser));

		PageResult<User> result = userService.getAllUsersExceptPaged(1L, 0);

		assertThat(result.getContent()).hasSize(1);
		assertThat(result.getTotalElements()).isEqualTo(15L);
		assertThat(result.getTotalPages()).isEqualTo(2);
	}

	@Test
	void getAllUsersExceptPaged_whenNoUsers_returnsEmptyPage() throws SQLException {
		when(userDao.countExcept(1L)).thenReturn(0L);
		when(userDao.findAllExceptPaged(anyLong(), anyInt(), anyLong()))
				.thenReturn(List.of());

		PageResult<User> result = userService.getAllUsersExceptPaged(1L, 0);

		assertThat(result.getContent()).isEmpty();
		assertThat(result.getTotalPages()).isEqualTo(0);
	}

	@Test
	void getAllUsersExceptPaged_whenDaoThrows_throwsDatabaseException() throws SQLException {
		when(userDao.countExcept(1L)).thenThrow(new SQLException());

		assertThatThrownBy(() -> userService.getAllUsersExceptPaged(1L, 0))
				.isInstanceOf(DatabaseException.class);
	}

	@Test
	void changePassword_whenOldPasswordCorrect_updatesPassword() throws SQLException {
		UserPasswordChangeDto dto = new UserPasswordChangeDto("oldPass", "newPass");

		when(userDao.findById(1L)).thenReturn(testUser);
		when(passwordEncoder.matches("oldPass", "hashedPassword")).thenReturn(true);
		when(passwordEncoder.encode("newPass")).thenReturn("newHashedPassword");

		try (MockedStatic<SecurityContextHolder> securityHolder =
					 mockStatic(SecurityContextHolder.class)) {

			SecurityContext securityContext = mock(SecurityContext.class);
			Authentication authentication = mock(Authentication.class);

			securityHolder.when(SecurityContextHolder::getContext).thenReturn(securityContext);
			when(securityContext.getAuthentication()).thenReturn(authentication);

			userService.changePassword(1L, dto);
		}

		verify(userDao).update(argThat(u -> u.getPassword().equals("newHashedPassword")));
	}

	@Test
	void changePassword_whenOldPasswordIncorrect_throwsPasswordMismatchException() throws SQLException {
		UserPasswordChangeDto dto = new UserPasswordChangeDto("wrongPass", "newPass");

		when(userDao.findById(1L)).thenReturn(testUser);
		when(passwordEncoder.matches("wrongPass", "hashedPassword")).thenReturn(false);

		assertThatThrownBy(() -> userService.changePassword(1L, dto))
				.isInstanceOf(PasswordMismatchException.class);
	}

	@Test
	void changePassword_whenNewPasswordSameAsOld_throwsIllegalArgumentException() throws SQLException {
		UserPasswordChangeDto dto = new UserPasswordChangeDto("oldPass", "oldPass");

		when(userDao.findById(1L)).thenReturn(testUser);
		when(passwordEncoder.matches("oldPass", "hashedPassword")).thenReturn(true);

		assertThatThrownBy(() -> userService.changePassword(1L, dto))
				.isInstanceOf(IllegalArgumentException.class)
				.hasMessageContaining("different");
	}

	@Test
	void createUser_whenValid_savesUser() throws SQLException {
		UserCreateDto dto = new UserCreateDto(
				"Adilkhan", "adil@test.com", "password",
				UserRole.CLIENT, Language.EN
		);

		when(passwordEncoder.encode("password")).thenReturn("hashedPassword");

		userService.createUser(dto);

		verify(userDao).save(argThat(u ->
				u.getName().equals("Adilkhan") &&
						u.getEmail().equals("adil@test.com") &&
						u.getPassword().equals("hashedPassword") &&
						u.isActive()
		));
	}

	@Test
	void createUser_whenEmailAlreadyExists_throwsUserAlreadyExistsException() throws SQLException {
		UserCreateDto dto = new UserCreateDto(
				"Adilkhan", "adil@test.com", "password",
				UserRole.CLIENT, Language.EN
		);

		when(passwordEncoder.encode(any())).thenReturn("hashed");

		SQLException uniqueViolation = mock(SQLException.class);
		when(uniqueViolation.getSQLState()).thenReturn("23505");
		when(userDao.save(any())).thenThrow(uniqueViolation);

		assertThatThrownBy(() -> userService.createUser(dto))
				.isInstanceOf(UserAlreadyExistsException.class);
	}

	@Test
	void updateProfile_whenValid_updatesUserFields() throws SQLException {
		UserProfileUpdateDto dto = new UserProfileUpdateDto("New Name", "new@test.com", Language.RU);

		when(userDao.findById(1L)).thenReturn(testUser);

		try (MockedStatic<SecurityContextHolder> securityHolder =
					 mockStatic(SecurityContextHolder.class)) {

			SecurityContext securityContext = mock(SecurityContext.class);
			Authentication authentication = mock(Authentication.class);

			securityHolder.when(SecurityContextHolder::getContext).thenReturn(securityContext);
			when(securityContext.getAuthentication()).thenReturn(authentication);

			userService.updateProfile(1L, dto);
		}

		verify(userDao).update(argThat(u ->
				u.getName().equals("New Name") &&
						u.getEmail().equals("new@test.com") &&
						u.getPreferredLanguage() == Language.RU
		));
	}

	@Test
	void updateProfile_whenDaoThrows_throwsDatabaseException() throws SQLException {
		UserProfileUpdateDto dto = new UserProfileUpdateDto("New Name", "new@test.com", Language.RU);

		when(userDao.findById(1L)).thenReturn(testUser);
		when(userDao.update(any())).thenThrow(new SQLException());

		assertThatThrownBy(() -> userService.updateProfile(1L, dto))
				.isInstanceOf(DatabaseException.class);
	}

	@Test
	void deleteUser_whenPasswordCorrect_deactivatesAccount() throws SQLException {
		when(passwordEncoder.matches("rawPassword", "hashedPassword")).thenReturn(true);

		Wallet wallet = Wallet.builder().id(1L).userId(1L).build();
		when(walletService.getWalletOrThrow(1L)).thenReturn(wallet);

		userService.deleteUser("rawPassword", testUserDetails);

		verify(walletService).assignWalletToUser(wallet, null);
		verify(userDao).updateIsActive(1L, false);
	}

	@Test
	void deleteUser_whenPasswordIncorrect_throwsIllegalArgumentException() {
		when(passwordEncoder.matches("wrongPassword", "hashedPassword")).thenReturn(false);

		assertThatThrownBy(() -> userService.deleteUser("wrongPassword", testUserDetails))
				.isInstanceOf(IllegalArgumentException.class);
	}

}

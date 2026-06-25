package com.golancer.dao;

import com.golancer.data.enums.Language;
import com.golancer.data.enums.UserRole;
import com.golancer.data.model.User;
import com.golancer.exception.user.UserNotFoundException;
import com.golancer.exception.user.UserUpdateException;
import com.golancer.mapper.UserMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.sql.SQLException;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("UserDao tests")
class UserDaoTest extends BaseDaoTest {

	private UserDao userDao;

	@BeforeEach
	void setUp() {
		userDao = new UserDao(dataSource, new UserMapper());
	}

	private User buildUser(String name, String email, UserRole role) {
		return User.builder()
				.name(name)
				.email(email)
				.password("hashedPassword")
				.role(role)
				.preferredLanguage(Language.EN)
				.isActive(true)
				.build();
	}

	private User saveUser(String name, String email, UserRole role) throws SQLException {
		return userDao.save(buildUser(name, email, role));
	}

	@Test
	void save_whenValid_assignsId() throws SQLException {
		User user = buildUser("Adilkhan", "adilkhan@test.com", UserRole.CLIENT);

		User saved = userDao.save(user);

		assertThat(saved.getId()).isNotNull();
		assertThat(saved.getId()).isPositive();
	}

	@Test
	void save_whenValid_persistsAllFields() throws SQLException {
		User user = buildUser("Adilkhan", "adilkhan@test.com", UserRole.FREELANCER);

		userDao.save(user);
		User found = userDao.findById(user.getId());

		assertThat(found.getName()).isEqualTo("Adilkhan");
		assertThat(found.getEmail()).isEqualTo("adilkhan@test.com");
		assertThat(found.getRole()).isEqualTo(UserRole.FREELANCER);
		assertThat(found.getPreferredLanguage()).isEqualTo(Language.EN);
		assertThat(found.isActive()).isTrue();
	}

	@Test
	void save_whenDuplicateEmail_throwsSQLException() throws SQLException {
		saveUser("Adilkhan", "adilkhan@test.com", UserRole.CLIENT);

		User duplicate = buildUser("Other", "adilkhan@test.com", UserRole.CLIENT);

		assertThatThrownBy(() -> userDao.save(duplicate))
				.isInstanceOf(SQLException.class)
				.satisfies(ex -> assertThat(((SQLException) ex).getSQLState()).isEqualTo("23505"));
	}

	@Test
	void findById_whenUserExists_returnsUser() throws SQLException {
		User saved = saveUser("Adilkhan", "adilkhan@test.com", UserRole.CLIENT);

		User found = userDao.findById(saved.getId());

		assertThat(found.getId()).isEqualTo(saved.getId());
		assertThat(found.getEmail()).isEqualTo("adilkhan@test.com");
	}

	@Test
	void findById_whenUserNotFound_throwsUserNotFoundException() {
		assertThatThrownBy(() -> userDao.findById(999L))
				.isInstanceOf(UserNotFoundException.class);
	}

	@Test
	void findByEmail_whenUserExists_returnsUser() throws SQLException {
		saveUser("Adilkhan", "adilkhan@test.com", UserRole.CLIENT);

		User found = userDao.findByEmail("adilkhan@test.com");

		assertThat(found.getEmail()).isEqualTo("adilkhan@test.com");
		assertThat(found.getName()).isEqualTo("Adilkhan");
	}

	@Test
	void findByEmail_whenUserNotFound_throwsUserNotFoundException() {
		assertThatThrownBy(() -> userDao.findByEmail("nonexistent@test.com"))
				.isInstanceOf(UserNotFoundException.class);
	}

	@Test
	void update_whenValid_persistsChanges() throws SQLException {
		User saved = saveUser("Adilkhan", "adilkhan@test.com", UserRole.CLIENT);

		saved.setName("Updated Name");
		saved.setEmail("updated@test.com");
		saved.setPreferredLanguage(Language.RU);

		userDao.update(saved);
		User found = userDao.findById(saved.getId());

		assertThat(found.getName()).isEqualTo("Updated Name");
		assertThat(found.getEmail()).isEqualTo("updated@test.com");
		assertThat(found.getPreferredLanguage()).isEqualTo(Language.RU);
	}

	@Test
	void update_whenUserNotFound_throwsUserUpdateException() {
		User nonExistent = buildUser("Ghost", "ghost@test.com", UserRole.CLIENT);
		nonExistent.setId(999L);

		assertThatThrownBy(() -> userDao.update(nonExistent))
				.isInstanceOf(UserUpdateException.class);
	}

	@Test
	void updateIsActive_whenBanUser_setsIsActiveFalse() throws SQLException {
		User saved = saveUser("Adilkhan", "adilkhan@test.com", UserRole.CLIENT);

		userDao.updateIsActive(saved.getId(), false);
		User found = userDao.findById(saved.getId());

		assertThat(found.isActive()).isFalse();
	}

	@Test
	void updateIsActive_whenUnbanUser_setsIsActiveTrue() throws SQLException {
		User saved = saveUser("Adilkhan", "adilkhan@test.com", UserRole.CLIENT);
		userDao.updateIsActive(saved.getId(), false);

		userDao.updateIsActive(saved.getId(), true);
		User found = userDao.findById(saved.getId());

		assertThat(found.isActive()).isTrue();
	}

	@Test
	void updateIsActive_whenUserNotFound_throwsUserNotFoundException() {
		assertThatThrownBy(() -> userDao.updateIsActive(999L, false))
				.isInstanceOf(UserNotFoundException.class);
	}

	@Test
	void countExcept_whenOtherUsersExist_returnsCorrectCount() throws SQLException {
		User user1 = saveUser("User1", "user1@test.com", UserRole.CLIENT);
		saveUser("User2", "user2@test.com", UserRole.FREELANCER);
		saveUser("User3", "user3@test.com", UserRole.ADMIN);

		Long count = userDao.countExcept(user1.getId());

		assertThat(count).isEqualTo(2L);
	}

	@Test
	void countExcept_whenNoOtherUsers_returnsZero() throws SQLException {
		User user = saveUser("Adilkhan", "adilkhan@test.com", UserRole.CLIENT);

		Long count = userDao.countExcept(user.getId());

		assertThat(count).isEqualTo(0L);
	}

	@Test
	void findAllExceptPaged_whenUsersExist_excludesSpecifiedUser() throws SQLException {
		User excluded = saveUser("Excluded", "excluded@test.com", UserRole.CLIENT);
		saveUser("User2", "user2@test.com", UserRole.FREELANCER);
		saveUser("User3", "user3@test.com", UserRole.ADMIN);

		List<User> result = userDao.findAllExceptPaged(excluded.getId(), 10, 0L);

		assertThat(result).hasSize(2);
		assertThat(result).noneMatch(u -> u.getId().equals(excluded.getId()));
	}

	@Test
	void findAllExceptPaged_whenPageSizeIsOne_returnsOneUser() throws SQLException {
		User excluded = saveUser("Excluded", "excluded@test.com", UserRole.CLIENT);
		saveUser("User2", "user2@test.com", UserRole.FREELANCER);
		saveUser("User3", "user3@test.com", UserRole.ADMIN);

		List<User> result = userDao.findAllExceptPaged(excluded.getId(), 1, 0L);

		assertThat(result).hasSize(1);
	}

	@Test
	void findAllExceptPaged_whenOffsetExceedsTotal_returnsEmptyList() throws SQLException {
		User excluded = saveUser("Excluded", "excluded@test.com", UserRole.CLIENT);
		saveUser("User2", "user2@test.com", UserRole.FREELANCER);

		List<User> result = userDao.findAllExceptPaged(excluded.getId(), 10, 100L);

		assertThat(result).isEmpty();
	}

	@Test
	void delete_whenUserExists_removesFromDatabase() throws SQLException {
		User saved = saveUser("Adilkhan", "adilkhan@test.com", UserRole.CLIENT);

		userDao.delete(saved.getId());

		assertThatThrownBy(() -> userDao.findById(saved.getId()))
				.isInstanceOf(UserNotFoundException.class);
	}

	@Test
	void delete_whenUserNotFound_throwsUserNotFoundException() {
		assertThatThrownBy(() -> userDao.delete(999L))
				.isInstanceOf(UserNotFoundException.class);
	}

}
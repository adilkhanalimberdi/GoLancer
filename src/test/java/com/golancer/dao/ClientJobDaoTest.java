package com.golancer.dao;

import com.golancer.data.enums.*;
import com.golancer.data.model.ClientJob;
import com.golancer.data.model.User;
import com.golancer.dto.clientJob.JobPreviewDto;
import com.golancer.exception.clientJob.ClientJobNotFoundException;
import com.golancer.exception.clientJob.ClientJobUpdateException;
import com.golancer.mapper.ClientJobMapper;
import com.golancer.mapper.UserMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("ClientJobDao tests")
public class ClientJobDaoTest extends BaseDaoTest {

	private ClientJobDao clientJobDao;
	private UserDao userDao;

	@BeforeEach
	void setUp() {
		clientJobDao = new ClientJobDao(dataSource, new ClientJobMapper());
		userDao = new UserDao(dataSource, new UserMapper());
	}

	private User buildUser() {
		return User.builder()
				.name("user1")
				.email("user1@gmail.com")
				.password("hashedPassword")
				.role(UserRole.CLIENT)
				.preferredLanguage(Language.EN)
				.isActive(true)
				.build();
	}

	private User saveUser() throws SQLException {
		return userDao.save(buildUser());
	}

	private ClientJob buildJob(String title, Long clientId) {
		return ClientJob.builder()
				.title(title)
				.description("description")
				.clientId(clientId)
				.jobType(JobType.HOURLY_RATE)
				.experienceLevel(ExperienceLevel.INTERMEDIATE)
				.budget(BigDecimal.TEN)
				.status(JobStatus.OPEN)
				.language(Language.EN)
				.build();
	}

	private ClientJob saveJob(Long clientId) throws SQLException {
		return clientJobDao.save(buildJob("this is a title", clientId));
	}

	@Test
	void save_whenValid_assignsId() throws SQLException {
		User user = saveUser();
		ClientJob job = buildJob("This is a title", user.getId());

		ClientJob saved = clientJobDao.save(job);

		assertThat(saved.getId()).isNotNull();
		assertThat(saved.getId()).isPositive();
	}

	@Test
	void save_whenValid_persistsAllFields() throws SQLException {
		User user = saveUser();
		ClientJob job = buildJob("This is a title", user.getId());

		clientJobDao.save(job);
		ClientJob found = clientJobDao.findById(job.getId());

		assertThat(found).isNotNull();
		assertThat(found.getId()).isEqualTo(job.getId());
		assertThat(found.getTitle()).isEqualTo(job.getTitle());
		assertThat(found.getClientId()).isEqualTo(job.getClientId());
		assertThat(found.getJobType()).isEqualTo(job.getJobType());
		assertThat(found.getBudget()).isEqualByComparingTo(job.getBudget());
		assertThat(found.getStatus()).isEqualTo(job.getStatus());
		assertThat(found.getExperienceLevel()).isEqualTo(job.getExperienceLevel());
		assertThat(found.getLanguage()).isEqualTo(job.getLanguage());
	}

	@Test
	void findById_whenJobExists_returnsClientJob() throws SQLException {
		User user = saveUser();
		ClientJob saved = saveJob(user.getId());

		ClientJob found = clientJobDao.findById(saved.getId());

		assertThat(found).isNotNull();
		assertThat(found.getId()).isEqualTo(saved.getId());
		assertThat(found.getTitle()).isEqualTo(saved.getTitle());
		assertThat(found.getClientId()).isEqualTo(saved.getClientId());
		assertThat(found.getJobType()).isEqualTo(saved.getJobType());
		assertThat(found.getBudget()).isEqualByComparingTo(saved.getBudget());
		assertThat(found.getStatus()).isEqualTo(saved.getStatus());
		assertThat(found.getExperienceLevel()).isEqualTo(saved.getExperienceLevel());
		assertThat(found.getLanguage()).isEqualTo(saved.getLanguage());
	}

	@Test
	void updateStatus_whenValid_worksAsExpected() throws SQLException {
		User user = saveUser();

		ClientJob updated;
		ClientJob saved = saveJob(user.getId());
		assertThat(saved.getStatus()).isEqualTo(JobStatus.OPEN);

		clientJobDao.updateStatus(saved.getId(), JobStatus.IN_PROGRESS);
		updated = clientJobDao.findById(saved.getId());
		assertThat(updated.getStatus()).isEqualTo(JobStatus.IN_PROGRESS);

		clientJobDao.updateStatus(saved.getId(), JobStatus.COMPLETED);
		updated = clientJobDao.findById(saved.getId());
		assertThat(updated.getStatus()).isEqualTo(JobStatus.COMPLETED);
	}

	@Test
	void updateStatus_whenJobNotExists_throwsClientJobUpdateException() {
		assertThatThrownBy(() -> clientJobDao.updateStatus(99999L, JobStatus.COMPLETED))
				.isInstanceOf(ClientJobUpdateException.class);
	}

	@Test
	void update_whenValid_worksAsExpected() throws SQLException {
		User user = saveUser();

		ClientJob saved = saveJob(user.getId());
		saved.setTitle("This is an updated title");
		saved.setBudget(BigDecimal.ONE);

		clientJobDao.update(saved);

		ClientJob found = clientJobDao.findById(saved.getId());
		assertThat(found.getTitle()).isEqualTo("This is an updated title");
		assertThat(found.getBudget()).isEqualByComparingTo(BigDecimal.ONE);
	}

	@Test
	void update_whenJobNotExists_throwsClientJobUpdateException() throws SQLException {
		User user = saveUser();
		ClientJob job = buildJob("Ghost Job", user.getId());
		job.setId(99999L);

		assertThatThrownBy(() -> clientJobDao.update(job))
				.isInstanceOf(ClientJobUpdateException.class);
	}

	@Test
	void delete_whenJobExists_removesFromDatabase() throws SQLException {
		User user = saveUser();

		ClientJob saved = saveJob(user.getId());
		clientJobDao.delete(saved.getId());

		assertThatThrownBy(() -> clientJobDao.findById(saved.getId()))
				.isInstanceOf(ClientJobNotFoundException.class);
	}

	@Test
	void delete_whenJobNotExists_throwsClientJobNotFoundException() {
		assertThatThrownBy(() -> clientJobDao.delete(10101L))
				.isInstanceOf(ClientJobNotFoundException.class);
	}

	@Test
	void countOpenJobsByFilter_withAllFiltersPassed_returnsCorrectCount() throws SQLException {
		User user = saveUser();
		saveJob(user.getId());

		Long count = clientJobDao.countOpenJobsByFilter("en", "title", ExperienceLevel.INTERMEDIATE, JobType.HOURLY_RATE);
		assertThat(count).isEqualTo(1L);
	}

	@Test
	void countOpenJobsByFilter_withNullFilters_returnsCorrectCount() throws SQLException {
		User user = saveUser();
		saveJob(user.getId());

		Long count = clientJobDao.countOpenJobsByFilter("en", "title", null, null);
		assertThat(count).isEqualTo(1L);
	}

	@Test
	void findPagedByFilters_withAllFiltersAndNewestSort_returnsPagedList() throws SQLException {
		User user = saveUser();
		ClientJob job = saveJob(user.getId());

		List<JobPreviewDto> jobs = clientJobDao.findPagedByFilters(
				"en", "title", "newest", ExperienceLevel.INTERMEDIATE, JobType.HOURLY_RATE, 10, 0L
		);

		assertThat(jobs).hasSize(1);
		assertThat(jobs.getFirst().id()).isEqualTo(job.getId());
		assertThat(jobs.getFirst().title()).isEqualTo(job.getTitle());
	}

	@Test
	void findPagedByFilters_withNullFiltersAndOldestSort_returnsPagedList() throws SQLException {
		User user = saveUser();
		ClientJob job = saveJob(user.getId());

		List<JobPreviewDto> jobs = clientJobDao.findPagedByFilters(
				"en", "title", "oldest", null, null, 10, 0L
		);

		assertThat(jobs).hasSize(1);
		assertThat(jobs.getFirst().id()).isEqualTo(job.getId());
	}
}
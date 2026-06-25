package com.golancer.dao;

import com.golancer.data.enums.*;
import com.golancer.data.model.ClientJob;
import com.golancer.data.model.JobApplication;
import com.golancer.data.model.User;
import com.golancer.dto.clientJob.JobSummaryDto;
import com.golancer.dto.jobApplication.ApplicantPreviewDto;
import com.golancer.dto.jobApplication.ApplicationPreviewDto;
import com.golancer.exception.jobApplication.JobApplicationNotFoundException;
import com.golancer.exception.jobApplication.JobApplicationUpdateException;
import com.golancer.mapper.ClientJobMapper;
import com.golancer.mapper.JobApplicationMapper;
import com.golancer.mapper.UserMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("JobApplicationDao Tests")
public class JobApplicationDaoTest extends BaseDaoTest {

	private JobApplicationDao applicationDao;
	private UserDao userDao;
	private ClientJobDao clientJobDao;

	private User client;
	private User freelancer;
	private ClientJob job;

	@BeforeEach
	void setUp() throws SQLException {
		applicationDao = new JobApplicationDao(dataSource, new JobApplicationMapper());
		userDao = new UserDao(dataSource, new UserMapper());
		clientJobDao = new ClientJobDao(dataSource, new ClientJobMapper());

		// Подготавливаем базовые сущности для foreign keys
		client = userDao.save(User.builder()
				.name("Client King")
				.email("client@gmail.com")
				.password("pass")
				.role(UserRole.CLIENT)
				.preferredLanguage(Language.EN)
				.isActive(true)
				.build());

		freelancer = userDao.save(User.builder()
				.name("Freelancer Pro")
				.email("free@gmail.com")
				.password("pass")
				.role(UserRole.FREELANCER)
				.preferredLanguage(Language.RU)
				.isActive(true)
				.build());

		job = clientJobDao.save(ClientJob.builder()
				.title("Build a Awesome Web App")
				.description("Need Spring Boot Backend")
				.clientId(client.getId())
				.jobType(JobType.FIXED_PRICE)
				.experienceLevel(ExperienceLevel.EXPERT)
				.budget(BigDecimal.valueOf(500))
				.status(JobStatus.OPEN)
				.language(Language.EN)
				.build());
	}

	private JobApplication buildApplication(Long jobId, Long freelancerId) {
		return JobApplication.builder()
				.jobId(jobId)
				.freelancerId(freelancerId)
				.coverLetter("I am the best candidate for this job!")
				.proposedPrice(BigDecimal.valueOf(450))
				.status(SubmissionStatus.PENDING)
				.build();
	}

	// =========================================================================
	//   ПРАВИЛЬНЫЕ ТЕСТЫ БАЗОВЫХ СЦЕНАРИЕВ (CRUD)
	// =========================================================================

	@Test
	void save_whenValid_assignsIdAndPersistsFields() throws SQLException {
		JobApplication app = buildApplication(job.getId(), freelancer.getId());

		JobApplication saved = applicationDao.save(app);

		assertThat(saved.getId()).isNotNull().isPositive();

		JobApplication found = applicationDao.findById(saved.getId());
		assertThat(found.getCoverLetter()).isEqualTo(app.getCoverLetter());
		assertThat(found.getProposedPrice()).isEqualByComparingTo(app.getProposedPrice());
		assertThat(found.getStatus()).isEqualTo(app.getStatus());
	}

	@Test
	void findById_whenNotExists_throwsJobApplicationNotFoundException() {
		assertThatThrownBy(() -> applicationDao.findById(99999L))
				.isInstanceOf(JobApplicationNotFoundException.class);
	}

	@Test
	void findAll_returnsAllApplications() throws SQLException {
		assertThat(applicationDao.findAll()).isEmpty();

		applicationDao.save(buildApplication(job.getId(), freelancer.getId()));

		List<JobApplication> apps = applicationDao.findAll();
		assertThat(apps).hasSize(1);
	}

	@Test
	void update_whenValid_updatesFields() throws SQLException {
		JobApplication saved = applicationDao.save(buildApplication(job.getId(), freelancer.getId()));
		saved.setCoverLetter("Updated cover letter");
		saved.setProposedPrice(BigDecimal.valueOf(600));
		saved.setStatus(SubmissionStatus.ACCEPTED);

		JobApplication updated = applicationDao.update(saved);

		JobApplication found = applicationDao.findById(updated.getId());
		assertThat(found.getCoverLetter()).isEqualTo("Updated cover letter");
		assertThat(found.getProposedPrice()).isEqualByComparingTo(BigDecimal.valueOf(600));
		assertThat(found.getStatus()).isEqualTo(SubmissionStatus.ACCEPTED);
	}

	@Test
	void update_whenNotExists_throwsJobApplicationUpdateException() {
		JobApplication ghostApp = buildApplication(job.getId(), freelancer.getId());
		ghostApp.setId(99999L);

		assertThatThrownBy(() -> applicationDao.update(ghostApp))
				.isInstanceOf(JobApplicationUpdateException.class);
	}

	@Test
	void updateStatus_whenValid_changesStatus() throws SQLException {
		JobApplication saved = applicationDao.save(buildApplication(job.getId(), freelancer.getId()));

		applicationDao.updateStatus(saved.getId(), SubmissionStatus.ACCEPTED);

		JobApplication found = applicationDao.findById(saved.getId());
		assertThat(found.getStatus()).isEqualTo(SubmissionStatus.ACCEPTED);
	}

	@Test
	void updateStatus_whenNotExists_throwsJobApplicationUpdateException() {
		assertThatThrownBy(() -> applicationDao.updateStatus(99999L, SubmissionStatus.REJECTED))
				.isInstanceOf(JobApplicationUpdateException.class);
	}

	@Test
	void delete_whenExists_removesRecord() throws SQLException {
		JobApplication saved = applicationDao.save(buildApplication(job.getId(), freelancer.getId()));

		applicationDao.delete(saved.getId());

		assertThatThrownBy(() -> applicationDao.findById(saved.getId()))
				.isInstanceOf(JobApplicationNotFoundException.class);
	}

	@Test
	void delete_whenNotExists_throwsJobApplicationNotFoundException() {
		assertThatThrownBy(() -> applicationDao.delete(99999L))
				.isInstanceOf(JobApplicationNotFoundException.class);
	}

	// =========================================================================
	//   ПОВЫШЕНИЕ ПОКРЫТИЯ СЛОЖНЫХ МЕТОДОВ (100% Jacoco Boost)
	// =========================================================================

	@Test
	void existsByJobIdAndFreelancerId_checksExistenceCorrectly() throws SQLException {
		assertThat(applicationDao.existsByJobIdAndFreelancerId(job.getId(), freelancer.getId())).isFalse();

		applicationDao.save(buildApplication(job.getId(), freelancer.getId()));

		assertThat(applicationDao.existsByJobIdAndFreelancerId(job.getId(), freelancer.getId())).isTrue();
	}

	@Test
	void countByFreelancerId_returnsCorrectCount() throws SQLException {
		assertThat(applicationDao.countByFreelancerId(freelancer.getId())).isEqualTo(0L);

		applicationDao.save(buildApplication(job.getId(), freelancer.getId()));

		assertThat(applicationDao.countByFreelancerId(freelancer.getId())).isEqualTo(1L);
	}

	@Test
	void findAllByJobId_returnsApplicationsForSpecificJob() throws SQLException {
		applicationDao.save(buildApplication(job.getId(), freelancer.getId()));

		List<JobApplication> apps = applicationDao.findAllByJobId(job.getId());
		assertThat(apps).hasSize(1);
		assertThat(apps.getFirst().getJobId()).isEqualTo(job.getId());
	}

	@Test
	void findAllByJobIdExcept_returnsOtherApplications() throws SQLException {
		// Создадим второго фрилансера для второй заявки
		User extraFreelancer = userDao.save(User.builder()
				.name("User 3").email("user3@mail.com").password("p").role(UserRole.FREELANCER).preferredLanguage(Language.EN).isActive(true).build());

		JobApplication app1 = applicationDao.save(buildApplication(job.getId(), freelancer.getId()));
		JobApplication app2 = applicationDao.save(buildApplication(job.getId(), extraFreelancer.getId()));

		// Запрашиваем все заявки для этой вакансии, кроме app1. Должна вернуться только app2.
		List<JobApplication> result = applicationDao.findAllByJobIdExcept(app1.getId());
		assertThat(result).hasSize(1);
		assertThat(result.get(0).getId()).isEqualTo(app2.getId());
	}

	@Test
	void findAllByFreelancerIdPaged_returnsCorrectDtoStructure() throws SQLException {
		JobApplication saved = applicationDao.save(buildApplication(job.getId(), freelancer.getId()));

		List<ApplicationPreviewDto> pagedList = applicationDao.findAllByFreelancerIdPaged(freelancer.getId(), 10, 0L);

		assertThat(pagedList).hasSize(1);
		ApplicationPreviewDto dto = pagedList.get(0);
		assertThat(dto.applicationId()).isEqualTo(saved.getId());
		assertThat(dto.clientId()).isEqualTo(client.getId());
		assertThat(dto.clientName()).isEqualTo(client.getName());
		assertThat(dto.jobTitle()).isEqualTo(job.getTitle());
	}

	@Test
	void updateStatusByJobIdExcept_updatesOtherApplications() throws SQLException {
		User extraFreelancer = userDao.save(User.builder()
				.name("User 4").email("user4@mail.com").password("p").role(UserRole.FREELANCER).preferredLanguage(Language.EN).isActive(true).build());

		JobApplication app1 = applicationDao.save(buildApplication(job.getId(), freelancer.getId()));
		JobApplication app2 = applicationDao.save(buildApplication(job.getId(), extraFreelancer.getId()));

		applicationDao.updateStatus(app1.getId(), SubmissionStatus.ACCEPTED);
		applicationDao.updateStatusByJobIdExcept(job.getId(), app1.getId(), SubmissionStatus.REJECTED);

		assertThat(applicationDao.findById(app1.getId()).getStatus()).isEqualTo(SubmissionStatus.ACCEPTED);
		assertThat(applicationDao.findById(app2.getId()).getStatus()).isEqualTo(SubmissionStatus.REJECTED);
	}

	@Test
	void findJobsWithApplicantsByClientId_coversBothWithAndWithoutApplicantsBranches() throws SQLException {
		// Сценарий 1: Вакансия с откликом фрилансера
		JobApplication savedApp = applicationDao.save(buildApplication(job.getId(), freelancer.getId()));

		// Сценарий 2: Создаем еще одну вакансию у этого же клиента, но на нее НИКТО не откликнулся (чтобы зайти в ветку else -> resultSet.wasNull())
		ClientJob emptyJob = clientJobDao.save(ClientJob.builder()
				.title("Empty Job").description("No one loves me").clientId(client.getId()).jobType(JobType.HOURLY_RATE).experienceLevel(ExperienceLevel.ENTRY_LEVEL).budget(BigDecimal.TEN).status(JobStatus.OPEN).language(Language.EN).build());

		Map<JobSummaryDto, List<ApplicantPreviewDto>> result = applicationDao.findJobsWithApplicantsByClientId(client.getId());

		// Проверяем, что в мапе теперь ровно 2 вакансии этого клиента
		assertThat(result).hasSize(2);

		// Ищем в результатах нашу первую заполненную вакансию и пустую
		JobSummaryDto fullJobDto = result.keySet().stream().filter(j -> j.id().equals(job.getId())).findFirst().orElseThrow();
		JobSummaryDto emptyJobDto = result.keySet().stream().filter(j -> j.id().equals(emptyJob.getId())).findFirst().orElseThrow();

		assertThat(result.get(fullJobDto)).hasSize(1);
		assertThat(result.get(fullJobDto).get(0).applicationId()).isEqualTo(savedApp.getId());

		// Самое главное для покрытия: проверяем ветку, где у вакансии нет аппликантов (список должен быть пустой)
		assertThat(result.get(emptyJobDto)).isEmpty();
	}
}
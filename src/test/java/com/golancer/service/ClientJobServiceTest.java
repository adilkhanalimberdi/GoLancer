package com.golancer.service;

import com.golancer.dao.ClientJobDao;
import com.golancer.data.enums.ExperienceLevel;
import com.golancer.data.enums.JobStatus;
import com.golancer.data.enums.JobType;
import com.golancer.data.enums.Language;
import com.golancer.data.model.ClientJob;
import com.golancer.data.model.PageResult;
import com.golancer.dto.clientJob.JobCreateDto;
import com.golancer.dto.clientJob.JobPreviewDto;
import com.golancer.exception.DatabaseException;
import com.golancer.exception.clientJob.ClientJobNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ClientJobServiceTest {

	@Mock
	private ClientJobDao clientJobDao;

	@InjectMocks
	private ClientJobService clientJobService;

	private ClientJob testJob;

	@BeforeEach
	void setUp() {
		testJob = ClientJob.builder()
				.id(1L)
				.title("Backend Developer")
				.description("Spring Boot project")
				.clientId(10L)
				.jobType(JobType.FIXED_PRICE)
				.experienceLevel(ExperienceLevel.INTERMEDIATE)
				.budget(BigDecimal.valueOf(1000))
				.status(JobStatus.OPEN)
				.language(Language.EN)
				.build();
	}

	@Test
	void getClientJob_whenJobExists_returnsJob() throws SQLException {
		when(clientJobDao.findById(1L)).thenReturn(testJob);

		ClientJob result = clientJobService.getClientJob(1L);

		assertThat(result.getId()).isEqualTo(1L);
		assertThat(result.getTitle()).isEqualTo("Backend Developer");
	}

	@Test
	void getClientJob_whenJobNotFound_throwsClientJobNotFoundException() throws SQLException {
		when(clientJobDao.findById(1L)).thenThrow(new ClientJobNotFoundException("not found"));

		assertThatThrownBy(() -> clientJobService.getClientJob(1L))
				.isInstanceOf(ClientJobNotFoundException.class);
	}

	@Test
	void getClientJob_whenDaoThrows_throwsDatabaseException() throws SQLException {
		when(clientJobDao.findById(1L)).thenThrow(new SQLException("db error"));

		assertThatThrownBy(() -> clientJobService.getClientJob(1L))
				.isInstanceOf(DatabaseException.class);
	}

	@Test
	void getFilteredClientJobsPaged_whenValidRequest_returnsPageResult() throws SQLException {
		List<JobPreviewDto> jobs = List.of(
				new JobPreviewDto(1L, "Backend Dev", "desc",
						JobType.FIXED_PRICE, ExperienceLevel.INTERMEDIATE,
						BigDecimal.valueOf(1000), JobStatus.OPEN, null, Language.EN)
		);

		when(clientJobDao.countOpenJobsByFilter("EN", "dev", null, null)).thenReturn(1L);
		when(clientJobDao.findPagedByFilters("EN", "dev", "newest", null, null, 5, 0L))
				.thenReturn(jobs);

		PageResult<JobPreviewDto> result =
				clientJobService.getFilteredClientJobsPaged("dev", "newest", "EN", null, null, 0);

		assertThat(result.getContent()).hasSize(1);
		assertThat(result.getTotalElements()).isEqualTo(1L);
		assertThat(result.getCurrentPage()).isEqualTo(0);
		assertThat(result.getTotalPages()).isEqualTo(1);
	}

	@Test
	void getFilteredClientJobsPaged_whenNoJobs_returnsEmptyPage() throws SQLException {
		when(clientJobDao.countOpenJobsByFilter(any(), any(), any(), any())).thenReturn(0L);
		when(clientJobDao.findPagedByFilters(any(), any(), any(), any(), any(), anyInt(), anyLong()))
				.thenReturn(List.of());

		PageResult<JobPreviewDto> result =
				clientJobService.getFilteredClientJobsPaged("", "newest", "EN", null, null, 0);

		assertThat(result.getContent()).isEmpty();
		assertThat(result.getTotalElements()).isEqualTo(0L);
		assertThat(result.getTotalPages()).isEqualTo(0);
	}

	@Test
	void getFilteredClientJobsPaged_whenDaoThrows_throwsDatabaseException() throws SQLException {
		when(clientJobDao.countOpenJobsByFilter(any(), any(), any(), any()))
				.thenThrow(new SQLException());

		assertThatThrownBy(() ->
				clientJobService.getFilteredClientJobsPaged("", "newest", "EN", null, null, 0))
				.isInstanceOf(DatabaseException.class);
	}

	@Test
	void createClientJob_whenValid_savesJobWithCorrectFields() throws SQLException {
		JobCreateDto dto = new JobCreateDto(
				"Backend Developer", "Spring Boot project",
				JobType.FIXED_PRICE, ExperienceLevel.INTERMEDIATE,
				BigDecimal.valueOf(1000), Language.EN
		);

		clientJobService.createClientJob(10L, dto);

		verify(clientJobDao).save(argThat(job ->
				job.getTitle().equals("Backend Developer") &&
						job.getClientId().equals(10L) &&
						job.getStatus() == JobStatus.OPEN &&
						job.getJobType() == JobType.FIXED_PRICE
		));
	}

	@Test
	void createClientJob_whenDaoThrows_throwsDatabaseException() throws SQLException {
		JobCreateDto dto = new JobCreateDto(
				"Backend Developer", "desc",
				JobType.FIXED_PRICE, ExperienceLevel.INTERMEDIATE,
				BigDecimal.valueOf(1000), Language.EN
		);

		when(clientJobDao.save(any())).thenThrow(new SQLException());

		assertThatThrownBy(() -> clientJobService.createClientJob(10L, dto))
				.isInstanceOf(DatabaseException.class);
	}

	@Test
	void changeStatus_whenValid_callsUpdateStatus() throws SQLException {
		clientJobService.changeStatus(1L, JobStatus.IN_PROGRESS);

		verify(clientJobDao).updateStatus(1L, JobStatus.IN_PROGRESS);
	}

	@Test
	void changeStatus_whenDaoThrows_throwsDatabaseException() throws SQLException {
		doThrow(new SQLException()).when(clientJobDao).updateStatus(1L, JobStatus.IN_PROGRESS);

		assertThatThrownBy(() -> clientJobService.changeStatus(1L, JobStatus.IN_PROGRESS))
				.isInstanceOf(DatabaseException.class);
	}

}

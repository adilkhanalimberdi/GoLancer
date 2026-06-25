package com.golancer.service;

import com.golancer.dao.JobApplicationDao;
import com.golancer.data.enums.*;
import com.golancer.data.model.*;
import com.golancer.dto.clientJob.JobSummaryDto;
import com.golancer.dto.jobApplication.ApplicantPreviewDto;
import com.golancer.dto.jobApplication.ApplicationCreateDto;
import com.golancer.dto.jobApplication.ApplicationPreviewDto;
import com.golancer.exception.DatabaseException;
import com.golancer.exception.jobApplication.DuplicateApplicationException;
import com.golancer.exception.jobApplication.JobApplicationNotFoundException;
import com.golancer.exception.wallet.InsufficientBalanceException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class JobApplicationServiceTest {

	@Mock
	private JobApplicationDao jobApplicationDao;

	@Mock
	private ClientJobService clientJobService;

	@InjectMocks
	private JobApplicationService jobApplicationService;

	private JobApplication testApplication;
	private ClientJob testJob;
	private CustomUserDetails testUserDetails;

	@BeforeEach
	void setUp() {
		testApplication = JobApplication.builder()
				.id(1L)
				.jobId(10L)
				.freelancerId(20L)
				.coverLetter("I am a good developer")
				.proposedPrice(BigDecimal.valueOf(500))
				.status(SubmissionStatus.PENDING)
				.build();

		testJob = ClientJob.builder()
				.id(10L)
				.clientId(30L)
				.status(JobStatus.OPEN)
				.budget(BigDecimal.valueOf(1000))
				.build();

		User user = User.builder()
				.id(20L)
				.email("freelancer@test.com")
				.password("hashed")
				.role(UserRole.FREELANCER)
				.preferredLanguage(Language.EN)
				.isActive(true)
				.build();

		testUserDetails = new CustomUserDetails(user);
	}

	@Test
	void getJobApplication_whenApplicationExists_returnsApplication() throws SQLException {
		when(jobApplicationDao.findById(1L)).thenReturn(testApplication);

		JobApplication result = jobApplicationService.getJobApplication(1L);

		assertThat(result.getId()).isEqualTo(1L);
		assertThat(result.getFreelancerId()).isEqualTo(20L);
	}

	@Test
	void getJobApplication_whenNotFound_throwsJobApplicationNotFoundException() throws SQLException {
		when(jobApplicationDao.findById(1L))
				.thenThrow(new JobApplicationNotFoundException("not found"));

		assertThatThrownBy(() -> jobApplicationService.getJobApplication(1L))
				.isInstanceOf(JobApplicationNotFoundException.class);
	}

	@Test
	void getJobApplication_whenDaoThrows_throwsDatabaseException() throws SQLException {
		when(jobApplicationDao.findById(1L)).thenThrow(new SQLException());

		assertThatThrownBy(() -> jobApplicationService.getJobApplication(1L))
				.isInstanceOf(DatabaseException.class);
	}

	@Test
	void getApplicationsByFreelancerIdPaged_whenApplicationsExist_returnsPageResult() throws SQLException {
		List<ApplicationPreviewDto> applications = List.of(
				new ApplicationPreviewDto(10L, "Client", 50L, "Java Job",
						JobType.FIXED_PRICE, 1L, null,
						BigDecimal.valueOf(500), SubmissionStatus.PENDING)
		);

		when(jobApplicationDao.countByFreelancerId(20L)).thenReturn(1L);
		when(jobApplicationDao.findAllByFreelancerIdPaged(eq(20L), eq(5), anyLong()))
				.thenReturn(applications);

		PageResult<ApplicationPreviewDto> result =
				jobApplicationService.getApplicationsByFreelancerIdPaged(20L, 0);

		assertThat(result.getContent()).hasSize(1);
		assertThat(result.getTotalElements()).isEqualTo(1L);
	}

	@Test
	void getApplicationsByFreelancerIdPaged_whenNoApplications_returnsEmptyPage() throws SQLException {
		when(jobApplicationDao.countByFreelancerId(20L)).thenReturn(0L);
		when(jobApplicationDao.findAllByFreelancerIdPaged(anyLong(), anyInt(), anyLong()))
				.thenReturn(List.of());

		PageResult<ApplicationPreviewDto> result =
				jobApplicationService.getApplicationsByFreelancerIdPaged(20L, 0);

		assertThat(result.getContent()).isEmpty();
		assertThat(result.getTotalPages()).isEqualTo(0);
	}

	@Test
	void getApplicationsByFreelancerIdPaged_whenDaoThrows_throwsDatabaseException() throws SQLException {
		when(jobApplicationDao.countByFreelancerId(20L)).thenThrow(new SQLException());

		assertThatThrownBy(() -> jobApplicationService.getApplicationsByFreelancerIdPaged(20L, 0))
				.isInstanceOf(DatabaseException.class);
	}

	@Test
	void getJobsWithApplicationsByClientId_whenDataExists_returnsMap() throws SQLException {
		JobSummaryDto jobDto = new JobSummaryDto(
				50L, "Java Job", JobStatus.OPEN, null,
				BigDecimal.valueOf(1000), JobType.FIXED_PRICE
		);
		Map<JobSummaryDto, List<ApplicantPreviewDto>> expected = Map.of(jobDto, List.of());

		when(jobApplicationDao.findJobsWithApplicantsByClientId(10L)).thenReturn(expected);

		Map<JobSummaryDto, List<ApplicantPreviewDto>> result =
				jobApplicationService.getJobsWithApplicationsByClientId(10L);

		assertThat(result).hasSize(1);
		assertThat(result).containsKey(jobDto);
	}

	@Test
	void getJobsWithApplicationsByClientId_whenDaoThrows_throwsDatabaseException() throws SQLException {
		when(jobApplicationDao.findJobsWithApplicantsByClientId(10L)).thenThrow(new SQLException());

		assertThatThrownBy(() -> jobApplicationService.getJobsWithApplicationsByClientId(10L))
				.isInstanceOf(DatabaseException.class);
	}

	@Test
	void hasFreelancerApplied_whenApplied_returnsTrue() throws SQLException {
		when(jobApplicationDao.existsByJobIdAndFreelancerId(10L, 20L)).thenReturn(true);

		assertThat(jobApplicationService.hasFreelancerApplied(10L, 20L)).isTrue();
	}

	@Test
	void hasFreelancerApplied_whenNotApplied_returnsFalse() throws SQLException {
		when(jobApplicationDao.existsByJobIdAndFreelancerId(10L, 20L)).thenReturn(false);

		assertThat(jobApplicationService.hasFreelancerApplied(10L, 20L)).isFalse();
	}

	@Test
	void hasFreelancerApplied_whenDaoThrows_throwsDatabaseException() throws SQLException {
		when(jobApplicationDao.existsByJobIdAndFreelancerId(10L, 20L))
				.thenThrow(new SQLException());

		assertThatThrownBy(() -> jobApplicationService.hasFreelancerApplied(10L, 20L))
				.isInstanceOf(DatabaseException.class);
	}

	@Test
	void createJobApplication_whenValid_savesApplicationWithCorrectFields() throws SQLException {
		ApplicationCreateDto dto = new ApplicationCreateDto("Good developer", BigDecimal.valueOf(500));

		when(jobApplicationDao.existsByJobIdAndFreelancerId(10L, 20L)).thenReturn(false);
		when(clientJobService.getClientJob(10L)).thenReturn(testJob);

		jobApplicationService.createJobApplication(10L, 20L, dto);

		verify(jobApplicationDao).save(argThat(app ->
				app.getJobId().equals(10L) &&
						app.getFreelancerId().equals(20L) &&
						app.getStatus() == SubmissionStatus.PENDING &&
						app.getProposedPrice().compareTo(BigDecimal.valueOf(500)) == 0
		));
	}

	@Test
	void createJobApplication_whenProposedPriceIsNull_usesBudgetAsPrice() throws SQLException {
		ApplicationCreateDto dto = new ApplicationCreateDto("Good developer", null);

		when(jobApplicationDao.existsByJobIdAndFreelancerId(10L, 20L)).thenReturn(false);
		when(clientJobService.getClientJob(10L)).thenReturn(testJob);

		jobApplicationService.createJobApplication(10L, 20L, dto);

		verify(jobApplicationDao).save(argThat(app ->
				app.getProposedPrice().compareTo(BigDecimal.valueOf(1000)) == 0
		));
	}

	@Test
	void createJobApplication_whenAlreadyApplied_throwsDuplicateApplicationException() throws SQLException {
		ApplicationCreateDto dto = new ApplicationCreateDto("cover", BigDecimal.valueOf(500));

		when(jobApplicationDao.existsByJobIdAndFreelancerId(10L, 20L)).thenReturn(true);

		assertThatThrownBy(() -> jobApplicationService.createJobApplication(10L, 20L, dto))
				.isInstanceOf(DuplicateApplicationException.class);
	}

	@Test
	void createJobApplication_whenProposedPriceIsNegative_throwsInsufficientBalanceException() throws SQLException {
		ApplicationCreateDto dto = new ApplicationCreateDto("cover", BigDecimal.valueOf(-100));

		when(jobApplicationDao.existsByJobIdAndFreelancerId(10L, 20L)).thenReturn(false);

		assertThatThrownBy(() -> jobApplicationService.createJobApplication(10L, 20L, dto))
				.isInstanceOf(InsufficientBalanceException.class);
	}

	@Test
	void createJobApplication_whenJobNotOpen_throwsIllegalStateException() throws SQLException {
		ApplicationCreateDto dto = new ApplicationCreateDto("cover", BigDecimal.valueOf(500));
		ClientJob closedJob = ClientJob.builder().id(10L).status(JobStatus.COMPLETED).build();

		when(jobApplicationDao.existsByJobIdAndFreelancerId(10L, 20L)).thenReturn(false);
		when(clientJobService.getClientJob(10L)).thenReturn(closedJob);

		assertThatThrownBy(() -> jobApplicationService.createJobApplication(10L, 20L, dto))
				.isInstanceOf(IllegalStateException.class)
				.hasMessageContaining("no longer accepting");
	}

	@Test
	void rejectApplication_whenValid_updatesStatusToRejected() throws SQLException {
		when(jobApplicationDao.findById(1L)).thenReturn(testApplication);
		when(clientJobService.getClientJob(10L)).thenReturn(testJob);

		jobApplicationService.rejectApplication(30L, 1L);

		verify(jobApplicationDao).updateStatus(1L, SubmissionStatus.REJECTED);
	}

	@Test
	void rejectApplication_whenNotClientOfJob_throwsAccessDeniedException() throws SQLException {
		when(jobApplicationDao.findById(1L)).thenReturn(testApplication);
		when(clientJobService.getClientJob(10L)).thenReturn(testJob);

		assertThatThrownBy(() -> jobApplicationService.rejectApplication(99L, 1L))
				.isInstanceOf(AccessDeniedException.class);
	}

	@Test
	void rejectApplication_whenApplicationNotPending_throwsIllegalStateException() throws SQLException {
		JobApplication acceptedApp = JobApplication.builder()
				.id(1L).jobId(10L).freelancerId(20L)
				.status(SubmissionStatus.ACCEPTED).build();

		when(jobApplicationDao.findById(1L)).thenReturn(acceptedApp);
		when(clientJobService.getClientJob(10L)).thenReturn(testJob);

		assertThatThrownBy(() -> jobApplicationService.rejectApplication(30L, 1L))
				.isInstanceOf(IllegalStateException.class)
				.hasMessageContaining("pending");
	}

	@Test
	void rejectApplication_whenJobNotOpen_throwsIllegalStateException() throws SQLException {
		ClientJob closedJob = ClientJob.builder()
				.id(10L).clientId(30L).status(JobStatus.IN_PROGRESS).build();

		when(jobApplicationDao.findById(1L)).thenReturn(testApplication);
		when(clientJobService.getClientJob(10L)).thenReturn(closedJob);

		assertThatThrownBy(() -> jobApplicationService.rejectApplication(30L, 1L))
				.isInstanceOf(IllegalStateException.class)
				.hasMessageContaining("accepting applications");
	}

	@Test
	void acceptApplication_whenValid_updatesStatusToAccepted() throws SQLException {
		jobApplicationService.acceptApplication(1L);

		verify(jobApplicationDao).updateStatus(1L, SubmissionStatus.ACCEPTED);
	}

	@Test
	void acceptApplication_whenDaoThrows_throwsDatabaseException() throws SQLException {
		doThrow(new SQLException()).when(jobApplicationDao).updateStatus(1L, SubmissionStatus.ACCEPTED);

		assertThatThrownBy(() -> jobApplicationService.acceptApplication(1L))
				.isInstanceOf(DatabaseException.class);
	}

	@Test
	void rejectOtherApplications_whenValid_updatesAllExcept() throws SQLException {
		jobApplicationService.rejectOtherApplications(10L, 1L);

		verify(jobApplicationDao).updateStatusByJobIdExcept(10L, 1L, SubmissionStatus.REJECTED);
	}

	@Test
	void deleteJobApplication_whenValid_deletesApplication() throws SQLException {
		JobApplication rejectedApp = JobApplication.builder()
				.id(1L).freelancerId(20L)
				.status(SubmissionStatus.REJECTED).build();

		when(jobApplicationDao.findById(1L)).thenReturn(rejectedApp);

		jobApplicationService.deleteJobApplication(1L, testUserDetails);

		verify(jobApplicationDao).delete(1L);
	}

	@Test
	void deleteJobApplication_whenNotOwner_throwsAccessDeniedException() throws SQLException {
		JobApplication otherFreelancerApp = JobApplication.builder()
				.id(1L).freelancerId(999L)
				.status(SubmissionStatus.REJECTED).build();

		when(jobApplicationDao.findById(1L)).thenReturn(otherFreelancerApp);

		assertThatThrownBy(() -> jobApplicationService.deleteJobApplication(1L, testUserDetails))
				.isInstanceOf(AccessDeniedException.class);
	}

	@Test
	void deleteJobApplication_whenStatusNotRejected_throwsIllegalStateException() throws SQLException {
		JobApplication pendingApp = JobApplication.builder()
				.id(1L).freelancerId(20L)
				.status(SubmissionStatus.PENDING).build();

		when(jobApplicationDao.findById(1L)).thenReturn(pendingApp);

		assertThatThrownBy(() -> jobApplicationService.deleteJobApplication(1L, testUserDetails))
				.isInstanceOf(IllegalStateException.class)
				.hasMessageContaining("rejected");
	}

}

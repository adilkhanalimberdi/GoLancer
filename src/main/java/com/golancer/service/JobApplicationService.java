package com.golancer.service;

import com.golancer.dao.JobApplicationDao;
import com.golancer.data.enums.JobStatus;
import com.golancer.data.enums.SubmissionStatus;
import com.golancer.data.model.ClientJob;
import com.golancer.data.model.CustomUserDetails;
import com.golancer.data.model.JobApplication;
import com.golancer.data.model.PageResult;
import com.golancer.dto.jobApplication.ApplicantPreviewDto;
import com.golancer.dto.clientJob.JobSummaryDto;
import com.golancer.dto.jobApplication.ApplicationPreviewDto;
import com.golancer.dto.jobApplication.ApplicationCreateDto;
import com.golancer.exception.DatabaseException;
import com.golancer.exception.jobApplication.DuplicateApplicationException;
import com.golancer.exception.jobApplication.JobApplicationNotFoundException;
import com.golancer.exception.wallet.InsufficientBalanceException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class JobApplicationService {

	private final JobApplicationDao jobApplicationDao;
	private final ClientJobService clientJobService;

	private final static int PAGE_SIZE = 5;

	public JobApplication getJobApplication(Long id) {
		try {
			return Optional.ofNullable(jobApplicationDao.findById(id))
					.orElseThrow(() -> new JobApplicationNotFoundException("Job Application with id " + id + " not found"));
		} catch (SQLException ex) {
			throw new DatabaseException("Failed to retrieve job application with id " + id, ex);
		}
	}

	public List<JobApplication> getApplications() {
		try {
			return jobApplicationDao.findAll();
		} catch (SQLException ex) {
			throw new DatabaseException("Failed to retrieve job applications", ex);
		}
	}

	public PageResult<ApplicationPreviewDto> getApplicationsByFreelancerIdPaged(Long freelancerId, int pageIndex) {
		try {
			long totalElements = jobApplicationDao.countByFreelancerId(freelancerId);

			PageResult.PageMeta meta = PageResult.calculate(totalElements, pageIndex, PAGE_SIZE);

			List<ApplicationPreviewDto> content = jobApplicationDao.findAllByFreelancerIdPaged(freelancerId, PAGE_SIZE, meta.offset());
			return new PageResult<>(content, meta.safePage(), meta.totalPages(), totalElements, PAGE_SIZE);
		} catch (SQLException ex) {
			throw new DatabaseException("Failed to retrieve applications by freelanceId: " + freelancerId, ex);
		}
	}

	public Map<JobSummaryDto, List<ApplicantPreviewDto>> getJobsWithApplicationsByClientId(Long clientId) {
		try {
			return jobApplicationDao.findJobsWithApplicantsByClientId(clientId);
		} catch (SQLException ex) {
			throw new DatabaseException("Failed to retrieve job applications", ex);
		}
	}

	@Transactional(rollbackFor = Exception.class)
	public void createJobApplication(Long jobId, Long freelancerId, ApplicationCreateDto dto) {
		if (hasFreelancerApplied(jobId, freelancerId)) {
			throw new DuplicateApplicationException("You have already applied to this job");
		}

		if (dto.proposedPrice() != null && dto.proposedPrice().compareTo(BigDecimal.ZERO) < 0) {
			throw new InsufficientBalanceException("Proposed price must be positive");
		}

		ClientJob job = clientJobService.getClientJob(jobId);
		if (job.getStatus() != JobStatus.OPEN) {
			throw new IllegalStateException("This job is no longer accepting applications");
		}

		BigDecimal finalPrice = dto.proposedPrice() != null
				? dto.proposedPrice()
				: job.getBudget();

		JobApplication jobApplication = JobApplication.builder()
				.jobId(jobId)
				.freelancerId(freelancerId)
				.coverLetter(dto.coverLetter())
				.proposedPrice(finalPrice)
				.status(SubmissionStatus.PENDING)
				.build();

		try {
			jobApplicationDao.save(jobApplication);
		} catch (SQLException ex) {
			throw new DatabaseException("Failed to create job application", ex);
		}
	}

	@Transactional(rollbackFor = Exception.class)
	public void rejectApplication(Long clientId, Long applicationId) {
		JobApplication application = getJobApplication(applicationId);
		ClientJob job = clientJobService.getClientJob(application.getJobId());

		if (!job.getClientId().equals(clientId)) {
			throw new AccessDeniedException("You are not allowed to reject this application");
		}

		if (application.getStatus() != SubmissionStatus.PENDING) {
			throw new IllegalStateException("This application is not in the pending state");
		}

		if (job.getStatus() != JobStatus.OPEN) {
			throw new IllegalStateException("Job is no longer accepting applications");
		}

		try {
			jobApplicationDao.updateStatus(applicationId, SubmissionStatus.REJECTED);
		} catch (SQLException ex) {
			throw new DatabaseException("Failed to reject application", ex);
		}
	}

	public boolean hasFreelancerApplied(Long jobId, Long freelancerId) {
		try {
			return jobApplicationDao.existsByJobIdAndFreelancerId(jobId, freelancerId);
		} catch (SQLException ex) {
			throw new DatabaseException("Failed to check application existence", ex);
		}
	}

	@Transactional(rollbackFor = Exception.class)
	public void acceptApplication(Long applicationId) {
		try {
			jobApplicationDao.updateStatus(applicationId, SubmissionStatus.ACCEPTED);
		} catch (SQLException ex) {
			throw new DatabaseException("Failed to accept application", ex);
		}
	}

	@Transactional(rollbackFor = Exception.class)
	public void rejectOtherApplications(Long jobId, Long applicationId) {
		try {
			jobApplicationDao.updateStatusByJobIdExcept(jobId, applicationId, SubmissionStatus.REJECTED);
		} catch (Exception e) {
			throw new DatabaseException("Failed to reject other applications", e);
		}
	}

	@Transactional(rollbackFor = Exception.class)
	public void deleteJobApplication(Long id, CustomUserDetails userDetails) {
		JobApplication jobApplication = getJobApplication(id);

		if (!jobApplication.getFreelancerId().equals(userDetails.getId())) {
			throw new AccessDeniedException("You are not allowed to delete this application");
		}

		if (jobApplication.getStatus() != SubmissionStatus.REJECTED) {
			throw new IllegalStateException("This application is not in the rejected state");
		}

		try {
			jobApplicationDao.delete(id);
		} catch (SQLException ex) {
			throw new DatabaseException("Failed to delete job application", ex);
		}
	}

}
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
import com.golancer.exception.wallet.InsufficientBalanceException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;

/**
 * Service class managing job applications submitted by freelancers to client jobs.
 * Controls submission constraints, review workflows (accept/reject), state sync, and isolation access rules.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class JobApplicationService {

	private final JobApplicationDao jobApplicationDao;
	private final ClientJobService clientJobService;

	private final static int PAGE_SIZE = 5;

	/**
	 * Retrieves a specific job application record by its database identity.
	 *
	 * @param id the unique application identifier
	 * @return the matched {@link JobApplication} entity
	 * @throws DatabaseException if an execution failure occurs in the repository layer
	 */
	public JobApplication getJobApplication(Long id) {
		try {
			return jobApplicationDao.findById(id);
		} catch (SQLException ex) {
			log.error("Database error while retrieving job application by Id: {}", id, ex);
			throw new DatabaseException("Failed to retrieve job application with id " + id, ex);
		}
	}

	/**
	 * Fetches all registered job applications stored inside the system database.
	 *
	 * @return a un-paged {@link List} of all {@link JobApplication} components
	 * @throws DatabaseException if data fetching statement execution fails
	 */
	public List<JobApplication> getApplications() {
		try {
			return jobApplicationDao.findAll();
		} catch (SQLException ex) {
			log.error("Database error while fetching global job applications list", ex);
			throw new DatabaseException("Failed to retrieve job applications", ex);
		}
	}

	/**
	 * Obtains a paginated collection of application overviews sent by a particular freelancer.
	 *
	 * @param freelancerId unique identifier of the submitting freelancer
	 * @param pageIndex    index reference of the calculated segment
	 * @return a metadata integrated {@link PageResult} tracking relevant {@link ApplicationPreviewDto} payloads
	 * @throws DatabaseException if metadata parsing or transaction extraction crashes
	 */
	public PageResult<ApplicationPreviewDto> getApplicationsByFreelancerIdPaged(Long freelancerId, int pageIndex) {
		try {
			long totalElements = jobApplicationDao.countByFreelancerId(freelancerId);

			PageResult.PageMeta meta = PageResult.calculate(totalElements, pageIndex, PAGE_SIZE);

			List<ApplicationPreviewDto> content = jobApplicationDao.findAllByFreelancerIdPaged(freelancerId, PAGE_SIZE, meta.offset());
			return new PageResult<>(content, meta.safePage(), meta.totalPages(), totalElements, PAGE_SIZE);
		} catch (SQLException ex) {
			log.error("Database error while fetching paginated applications for freelancer Id: {}", freelancerId, ex);
			throw new DatabaseException("Failed to retrieve applications by freelanceId: " + freelancerId, ex);
		}
	}

	/**
	 * Maps published job vacancies to their incoming applicant records for specific project authors.
	 *
	 * @param clientId the identifier of the vacancy publisher
	 * @return a structured {@link Map} aligning summaries to lists of candidate previews
	 * @throws DatabaseException if nested relation data mapping statements crash
	 */
	public Map<JobSummaryDto, List<ApplicantPreviewDto>> getJobsWithApplicationsByClientId(Long clientId) {
		try {
			return jobApplicationDao.findJobsWithApplicantsByClientId(clientId);
		} catch (SQLException ex) {
			log.error("Database error while assembling client job application mapping for client Id: {}", clientId, ex);
			throw new DatabaseException("Failed to retrieve job applications", ex);
		}
	}

	/**
	 * Registers a freelancer's response to an open job vacancy and computes pricing fallback boundaries.
	 *
	 * @param jobId        the job listing reference identity
	 * @param freelancerId the submitting candidate account identity
	 * @param dto          payload setup tracking letter strings and specific bid prices
	 * @throws DuplicateApplicationException if candidate records verify a pre-existing statement match
	 * @throws InsufficientBalanceException if negative pricing structures are provided
	 * @throws IllegalStateException         if target employment post is not strictly set to JobStatus.OPEN
	 * @throws DatabaseException            if system persistence operations fail
	 */
	@Transactional(rollbackFor = Exception.class)
	public void createJobApplication(Long jobId, Long freelancerId, ApplicationCreateDto dto) {
		if (hasFreelancerApplied(jobId, freelancerId)) {
			log.warn("Application entry rejected: Freelancer {} already applied to Job {}", freelancerId, jobId);
			throw new DuplicateApplicationException("You have already applied to this job");
		}

		if (dto.proposedPrice() != null && dto.proposedPrice().compareTo(BigDecimal.ZERO) < 0) {
			log.warn("Application entry rejected: Negative proposed bid {} from freelancer ID {}", dto.proposedPrice(), freelancerId);
			throw new InsufficientBalanceException("Proposed price must be positive");
		}

		ClientJob job = clientJobService.getClientJob(jobId);
		if (job.getStatus() != JobStatus.OPEN) {
			log.warn("Application entry rejected: Job listing {} status state is currently {}", jobId, job.getStatus());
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
			log.info("Freelancer Is {} successfully submitted an application for Job Id {} with bid price {}", freelancerId, jobId, finalPrice);
		} catch (SQLException ex) {
			log.error("Database error while saving job application entry for freelancer Id: {}", freelancerId, ex);
			throw new DatabaseException("Failed to create job application", ex);
		}
	}

	/**
	 * Explicitly sets a pending application state directly to a rejected status marker.
	 *
	 * @param clientId      the verification identifier of the job publisher execution author
	 * @param applicationId target submission tracker key
	 * @throws AccessDeniedException if the client configuration doesn't hold key ownership matching boundaries
	 * @throws IllegalStateException if application status isn't PENDING or parent job structure isn't OPEN
	 * @throws DatabaseException     if transactional table status updates crash
	 */
	@Transactional(rollbackFor = Exception.class)
	public void rejectApplication(Long clientId, Long applicationId) {
		JobApplication application = getJobApplication(applicationId);
		ClientJob job = clientJobService.getClientJob(application.getJobId());

		if (!job.getClientId().equals(clientId)) {
			log.warn("Security violation: Client Id {} tried to reject Application Id {} owned by Client Id {}", clientId, applicationId, job.getClientId());
			throw new AccessDeniedException("You are not allowed to reject this application");
		}

		if (application.getStatus() != SubmissionStatus.PENDING) {
			log.warn("Rejection workflow aborted: Application Id {} is already marked as {}", applicationId, application.getStatus());
			throw new IllegalStateException("This application is not in the pending state");
		}

		if (job.getStatus() != JobStatus.OPEN) {
			log.warn("Rejection workflow aborted: Parent job listing {} is closed", job.getId());
			throw new IllegalStateException("Job is no longer accepting applications");
		}

		try {
			jobApplicationDao.updateStatus(applicationId, SubmissionStatus.REJECTED);
			log.info("Application Id {} has been successfully rejected by client Id {}", applicationId, clientId);
		} catch (SQLException ex) {
			log.error("Database error during workflow application rejection for Id: {}", applicationId, ex);
			throw new DatabaseException("Failed to reject application", ex);
		}
	}

	/**
	 * Evaluates whether a freelancer has a pre-existing system interaction profile matched with a specific job listing.
	 *
	 * @param jobId        target job identity tracker
	 * @param freelancerId target freelancer profile tracker
	 * @return true if an entry intersection matches parameters perfectly, false otherwise
	 * @throws DatabaseException if access verification statements fail
	 */
	public boolean hasFreelancerApplied(Long jobId, Long freelancerId) {
		try {
			return jobApplicationDao.existsByJobIdAndFreelancerId(jobId, freelancerId);
		} catch (SQLException ex) {
			log.error("Database error while testing application unique matching constraint keys for job: {}, freelancer: {}", jobId, freelancerId, ex);
			throw new DatabaseException("Failed to check application existence", ex);
		}
	}

	/**
	 * Shifts a target application record state marker safely to an accepted condition indicator.
	 *
	 * @param applicationId target framework submission reference tracking key
	 * @throws DatabaseException if statement parsing or modification updates drop
	 */
	@Transactional(rollbackFor = Exception.class)
	public void acceptApplication(Long applicationId) {
		try {
			jobApplicationDao.updateStatus(applicationId, SubmissionStatus.ACCEPTED);
			log.info("Application ID {} status has been programmatically set to ACCEPTED", applicationId);
		} catch (SQLException ex) {
			log.error("Database error while upgrading application ID to accepted state: {}", applicationId, ex);
			throw new DatabaseException("Failed to accept application", ex);
		}
	}

	/**
	 * Sweeps across a job's incoming submission array and mass-rejects competing entries except a designated pick.
	 *
	 * @param jobId         parent scope job assignment key
	 * @param applicationId chosen application exception token to protect from cancellation updates
	 * @throws DatabaseException if bulk database criteria updating fails
	 */
	@Transactional(rollbackFor = Exception.class)
	public void rejectOtherApplications(Long jobId, Long applicationId) {
		try {
			jobApplicationDao.updateStatusByJobIdExcept(jobId, applicationId, SubmissionStatus.REJECTED);
			log.info("All alternative applications matching Job Id {} have been rejected except Application Id {}", jobId, applicationId);
		} catch (SQLException ex) {
			log.error("Database error while executing mass cancellation updates for competing applications on Job Id: {}", jobId, ex);
			throw new DatabaseException("Failed to reject other applications", ex);
		}
	}

	/**
	 * Permits freelancers to logically sweep away their rejected responses out of user interfaces.
	 *
	 * @param id          target context item allocation index
	 * @param userDetails credentials principal session map verification pointer
	 * @throws AccessDeniedException if candidate request credentials decouple from item owner definitions
	 * @throws IllegalStateException if application status parameters aren't explicitly matching REJECTED markers
	 * @throws DatabaseException     if relational deletion operations fail
	 */
	@Transactional(rollbackFor = Exception.class)
	public void deleteJobApplication(Long id, CustomUserDetails userDetails) {
		JobApplication jobApplication = getJobApplication(id);

		if (!jobApplication.getFreelancerId().equals(userDetails.getId())) {
			log.warn("Security violation: User {} tried to delete application entry Id {} owned by Freelancer {}", userDetails.getId(), id, jobApplication.getFreelancerId());
			throw new AccessDeniedException("You are not allowed to delete this application");
		}

		if (jobApplication.getStatus() != SubmissionStatus.REJECTED) {
			log.warn("Deletion layout aborted: Freelancer entry Id {} is still in non-cancelled state: {}", id, jobApplication.getStatus());
			throw new IllegalStateException("This application is not in the rejected state");
		}

		try {
			jobApplicationDao.delete(id);
			log.info("Job application Id {} has been completely removed from storage by freelancer Id {}", id, userDetails.getId());
		} catch (SQLException ex) {
			log.error("Database error while executing hard deletion statements on application entry Id: {}", id, ex);
			throw new DatabaseException("Failed to delete job application", ex);
		}
	}

}
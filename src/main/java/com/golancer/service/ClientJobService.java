package com.golancer.service;

import com.golancer.dao.ClientJobDao;
import com.golancer.data.enums.ExperienceLevel;
import com.golancer.data.enums.JobStatus;
import com.golancer.data.enums.JobType;
import com.golancer.data.model.ClientJob;
import com.golancer.data.model.PageResult;
import com.golancer.dto.clientJob.JobPreviewDto;
import com.golancer.dto.clientJob.JobCreateDto;
import com.golancer.exception.DatabaseException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.SQLException;
import java.util.List;

/**
 * Service class responsible for managing client job listings, including creation,
 * status transitions, and advanced filtering with paginated results.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ClientJobService {

	private final ClientJobDao clientJobDao;

	private static final int PAGE_SIZE = 5;

	/**
	 * Retrieves a client job listing by its unique identifier.
	 *
	 * @param id the unique ID of the client job
	 * @return the found {@link ClientJob} entity
	 * @throws DatabaseException if a database access error occurs during retrieval
	 */
	public ClientJob getClientJob(Long id) throws DatabaseException {
		try {
			return clientJobDao.findById(id);
		} catch (SQLException ex) {
			log.error("Database error while retrieving client job by Id: {}", id, ex);
			throw new DatabaseException("Failed to retrieve client job by id: " + id, ex);
		}
	}

	/**
	 * Fetches a paginated and filtered list of active client job listings based on various criteria.
	 *
	 * @param q               search query matching title or description
	 * @param sort            sorting order string (e.g., date, budget)
	 * @param language        programming language/tech filter
	 * @param experienceLevel experience level constraints
	 * @param jobType         type of employment contract
	 * @param pageIndex      the requested page index
	 * @return a {@link PageResult} holding the safe metadata and a list of matched {@link JobPreviewDto}
	 * @throws DatabaseException if a data scale aggregation or database selection error occurs
	 */
	public PageResult<JobPreviewDto> getFilteredClientJobsPaged(
			String q,
			String sort,
			String language,
			ExperienceLevel experienceLevel,
			JobType jobType,
			Integer pageIndex
	) {
		log.debug("Fetching filtered client jobs with criteria - query: '{}', sort: '{}', language: '{}', level: {}, type: {}, page: {}",
				q, sort, language, experienceLevel, jobType, pageIndex);
		try {
			long totalElements = clientJobDao.countOpenJobsByFilter(language, q, experienceLevel, jobType);
			PageResult.PageMeta meta = PageResult.calculate(totalElements, pageIndex, PAGE_SIZE);

			List<JobPreviewDto> content = clientJobDao.findPagedByFilters(language, q, sort, experienceLevel, jobType, PAGE_SIZE, meta.offset());

			return new PageResult<>(content, meta.safePage(), meta.totalPages(), totalElements, PAGE_SIZE);
		} catch (SQLException ex) {
			log.error("Database error while searching client jobs with filters", ex);
			throw new DatabaseException("Failed to retrieve client jobs", ex);
		}
	}

	/**
	 * Publishes a new client job vacancy announcement inside the system platform.
	 *
	 * @param clientId the identifier of the client who posts the job
	 * @param dto      the payload config containing job fields
	 * @throws DatabaseException if a database storage failure occurs inside the transaction
	 */
	@Transactional(rollbackFor = Exception.class)
	public void createClientJob(Long clientId, JobCreateDto dto) {
		ClientJob clientJob = ClientJob.builder()
				.title(dto.title())
				.description(dto.description())
				.clientId(clientId)
				.jobType(dto.jobType())
				.experienceLevel(dto.experienceLevel())
				.budget(dto.budget())
				.status(JobStatus.OPEN)
				.language(dto.language())
				.build();

		try {
			clientJobDao.save(clientJob);
			log.info("Client ID {} successfully created a new job vacancy titled: '{}'", clientId, dto.title());
		} catch (SQLException ex) {
			log.error("Database error during saving new client job for client Id: {}", clientId, ex);
			throw new DatabaseException("Failed to create client job due to database error", ex);
		}
	}

	/**
	 * Updates operational operational visibility state markers on an active job posting.
	 *
	 * @param jobId  the unique ID of the target job
	 * @param status the new target execution {@link JobStatus}
	 * @throws DatabaseException if statement compilation or database connection updates fail
	 */
	@Transactional(rollbackFor = Exception.class)
	public void changeStatus(Long jobId, JobStatus status) {
		try {
			clientJobDao.updateStatus(jobId, status);
			log.info("Job ID {} changed operational status state seamlessly to {}", jobId, status);
		} catch (SQLException ex) {
			log.error("Database error while shifting status to {} for job Id: {}", status, jobId, ex);
			throw new DatabaseException("Failed to change status of client job", ex);
		}
	}

}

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
import com.golancer.exception.clientJob.ClientJobNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.SQLException;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ClientJobService {

	private final ClientJobDao clientJobDao;

	private static final int PAGE_SIZE = 5;

	public ClientJob getClientJob(Long id) throws DatabaseException {
		try {
			ClientJob clientJob = clientJobDao.findById(id);

			if (clientJob == null) {
				throw new ClientJobNotFoundException("Client job with id " + id + " not found");
			}

			return clientJob;
		} catch (SQLException ex) {
			throw new DatabaseException("Failed to retrieve client job by id: " + id, ex);
		}
	}

	public PageResult<JobPreviewDto> getFilteredClientJobsPaged(
			String q,
			String sort,
			String language,
			ExperienceLevel experienceLevel,
			JobType jobType,
			Integer pageIndex
	) {
		try {
			long totalElements = clientJobDao.countOpenJobsByFilter(language, q, experienceLevel, jobType);
			PageResult.PageMeta meta = PageResult.calculate(totalElements, pageIndex, PAGE_SIZE);

			List<JobPreviewDto> content = clientJobDao.findPagedByFilters(language, q, sort, experienceLevel, jobType, PAGE_SIZE, meta.offset());

			return new PageResult<>(content, meta.safePage(), meta.totalPages(), totalElements, PAGE_SIZE);
		} catch (SQLException ex) {
			throw new DatabaseException("Failed to retrieve client jobs", ex);
		}
	}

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
		} catch (SQLException ex) {
			throw new DatabaseException("Failed to create client job due to database error", ex);
		}
	}

	@Transactional(rollbackFor = Exception.class)
	public void changeStatus(Long jobId, JobStatus status) {
		try {
			clientJobDao.updateStatus(jobId, status);
		} catch (SQLException ex) {
			throw new DatabaseException("Failed to change status of client job", ex);
		}
	}

}

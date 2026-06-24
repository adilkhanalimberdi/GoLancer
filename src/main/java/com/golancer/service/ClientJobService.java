package com.golancer.service;

import com.golancer.dao.ClientJobDao;
import com.golancer.data.enums.ExperienceLevel;
import com.golancer.data.enums.JobStatus;
import com.golancer.data.enums.JobType;
import com.golancer.data.model.ClientJob;
import com.golancer.data.model.PageResult;
import com.golancer.dto.JobPreviewDto;
import com.golancer.dto.clientJob.ClientJobCreateDto;
import com.golancer.dto.clientJob.ClientJobUpdateDto;
import com.golancer.exception.DatabaseException;
import com.golancer.exception.clientJob.ClientJobCreationException;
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


	public List<ClientJob> getAllJobs() {
		try {
			return clientJobDao.findAll();
		} catch (SQLException ex) {
			throw new DatabaseException("Failed to retrieve all clientJobs", ex);
		}
	}

	public List<ClientJob> getAllJobsByClientId(Long clientId) {
		try {
			return clientJobDao.findByClientId(clientId);
		} catch (SQLException ex) {
			throw new DatabaseException("Failed to retrieve all clientJobs", ex);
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
		Long totalElements;
		List<JobPreviewDto> content;

		try {
			totalElements = clientJobDao.countOpensByLangSearchExperienceLevelType(language, q, experienceLevel, jobType);
		} catch (SQLException ex) {
			throw new DatabaseException("Failed to count clientJobs", ex);
		}

		int totalPages = (int) Math.ceil((double) totalElements / PAGE_SIZE);
		int safePage = Math.max(0, Math.min(pageIndex, Math.max(totalPages - 1, 0)));
		Long offset = (long) safePage * PAGE_SIZE;

		try {
			content = clientJobDao.findByLangSearchSortPaged(language, q, sort, experienceLevel, jobType, PAGE_SIZE, offset);
		} catch (SQLException ex) {
			throw new DatabaseException("Failed to retrieve all clientJobs", ex);
		}

		return new PageResult<>(content, safePage, totalPages, totalElements, PAGE_SIZE);
	}

	@Transactional(rollbackFor = Exception.class)
	public ClientJob createClientJob(Long clientId, ClientJobCreateDto dto) {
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
			ClientJob createdClientJob = clientJobDao.save(clientJob);

			if (createdClientJob == null || createdClientJob.getId() == null) {
				throw new ClientJobCreationException("Creating client job failed");
			}

			return createdClientJob;
		} catch (SQLException ex) {
			throw new DatabaseException("Failed to create client job due to database error", ex);
		}
	}

	@Transactional(rollbackFor = Exception.class)
	public void changeStatus(Long jobId, JobStatus status) {
		try {
			clientJobDao.changeStatus(jobId, status);
		} catch (SQLException ex) {
			throw new DatabaseException("Failed to change status of client job", ex);
		}
	}

	@Transactional(rollbackFor = Exception.class)
	public ClientJob updateClientJob(Long id, ClientJobUpdateDto dto) {
		ClientJob clientJob = getClientJob(id);
		clientJob.setTitle(dto.title());
		clientJob.setDescription(dto.description());
		clientJob.setJobType(dto.jobType());
		clientJob.setExperienceLevel(dto.experienceLevel());
		clientJob.setBudget(dto.budget());
		clientJob.setStatus(dto.status());
		clientJob.setLanguage(dto.language());

		try {
			return clientJobDao.update(clientJob);
		} catch (SQLException ex) {
			throw new DatabaseException("Failed to update client job", ex);
		}
	}

	public void deleteClientJob(Long id) {
		try {
			clientJobDao.delete(id);
		} catch (SQLException ex) {
			throw new DatabaseException("Failed to delete client job", ex);
		}
	}

}

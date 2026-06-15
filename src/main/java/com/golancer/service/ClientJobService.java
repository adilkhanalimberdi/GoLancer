package com.golancer.service;

import com.golancer.dao.ClientJobDao;
import com.golancer.data.model.ClientJob;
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

	public List<ClientJob> getAllClientJobs() {
		try {
			return clientJobDao.findAll();
		} catch (SQLException ex) {
			throw new DatabaseException("Failed to retrieve all clientJobs", ex);
		}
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
				.status(dto.status())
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

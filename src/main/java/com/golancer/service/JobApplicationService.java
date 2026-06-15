package com.golancer.service;

import com.golancer.dao.JobApplicationDao;
import com.golancer.data.model.JobApplication;
import com.golancer.dto.jobApplication.JobApplicationCreateDto;
import com.golancer.dto.jobApplication.JobApplicationUpdateDto;
import com.golancer.exception.DatabaseException;
import com.golancer.exception.jobApplication.JobApplicationCreationException;
import com.golancer.exception.jobApplication.JobApplicationNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.SQLException;
import java.util.List;

@Service
@RequiredArgsConstructor
public class JobApplicationService {

	private final JobApplicationDao jobApplicationDao;

	public JobApplication getJobApplication(Long id) {
		try {
			JobApplication jobApplication = jobApplicationDao.findById(id);

			if (jobApplication == null || jobApplication.getId() == null) {
				throw new JobApplicationNotFoundException("Job Application with id " + id + " not found");
			}

			return jobApplication;
		} catch (SQLException ex) {
			throw new DatabaseException("Failed to retrieve job application with id " + id, ex);
		}
	}

	public List<JobApplication> getJobApplications() {
		try {
			return jobApplicationDao.findAll();
		} catch (SQLException ex) {
			throw new DatabaseException("Failed to retrieve job applications", ex);
		}
	}

	@Transactional(rollbackFor = Exception.class)
	public JobApplication createJobApplication(Long jobId, Long freelancerId, JobApplicationCreateDto dto) {
		JobApplication jobApplication = JobApplication.builder()
				.jobId(jobId)
				.freelancerId(freelancerId)
				.coverLetter(dto.coverLetter())
				.purposedPrice(dto.purposedPrice())
				.status(dto.status())
				.build();

		try {
			JobApplication createdApplication = jobApplicationDao.save(jobApplication);

			if (createdApplication == null || createdApplication.getId() == null) {
				throw new JobApplicationCreationException("Creating job application failed");
			}

			return createdApplication;
		} catch (SQLException ex) {
			throw new DatabaseException("Failed to create job application", ex);
		}
	}

	@Transactional(rollbackFor = Exception.class)
	public JobApplication updateJobApplication(Long id, JobApplicationUpdateDto dto) {
		JobApplication jobApplication = getJobApplication(id);
		jobApplication.setCoverLetter(dto.coverLetter());
		jobApplication.setPurposedPrice(dto.purposedPrice());
		jobApplication.setStatus(dto.status());

		try {
			return jobApplicationDao.update(jobApplication);
		} catch (SQLException ex) {
			throw new DatabaseException("Failed to update job application", ex);
		}
	}

	public void deleteJobApplication(Long id) {
		try {
			jobApplicationDao.delete(id);
		} catch (SQLException ex) {
			throw new DatabaseException("Failed to delete job application", ex);
		}
	}

}
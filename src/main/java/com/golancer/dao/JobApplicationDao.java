package com.golancer.dao;

import com.golancer.data.enums.SubmissionStatus;
import com.golancer.data.model.JobApplication;
import com.golancer.dto.jobApplication.ApplicantPreviewDto;
import com.golancer.dto.clientJob.JobSummaryDto;
import com.golancer.dto.jobApplication.ApplicationPreviewDto;
import com.golancer.exception.jobApplication.JobApplicationCreationException;
import com.golancer.exception.jobApplication.JobApplicationNotFoundException;
import com.golancer.exception.jobApplication.JobApplicationUpdateException;
import com.golancer.mapper.JobApplicationMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;

import javax.sql.DataSource;
import java.sql.*;
import java.util.*;

@Slf4j
@Repository
public class JobApplicationDao extends BaseDao {

	private final JobApplicationMapper jobApplicationMapper;

	public JobApplicationDao(DataSource dataSource, JobApplicationMapper jobApplicationMapper) {
		super(dataSource);
		this.jobApplicationMapper = jobApplicationMapper;
	}

	public boolean existsByJobIdAndFreelancerId(Long jobId, Long freelancerId) throws SQLException {
		String query = "select exists(select 1 from job_applications where job_id = ? and freelancer_id = ?)";

		Connection connection = getConnection();
		try (PreparedStatement statement = connection.prepareStatement(query)) {
			statement.setLong(1, jobId);
			statement.setLong(2, freelancerId);

			try (ResultSet resultSet = statement.executeQuery()) {
				resultSet.next();
				return resultSet.getBoolean(1);
			}
		} finally {
			releaseConnection(connection);
		}
	}

	public Long countByFreelancerId(Long freelancerId) throws SQLException {
		String query = "select count(*) " +
				"from job_applications ja " +
				"join client_jobs cj on ja.job_id = cj.id " +
				"join users u on u.id = cj.client_id " +
				"where ja.freelancer_id = ? ";

		Connection connection = getConnection();
		try (PreparedStatement statement = connection.prepareStatement(query)) {
			statement.setLong(1, freelancerId);

			try (ResultSet resultSet = statement.executeQuery()) {
				if (resultSet.next()) {
					return resultSet.getLong(1);
				}
			}
		} finally {
			releaseConnection(connection);
		}

		return 0L;
	}

	public JobApplication findById(Long id) throws SQLException {
		JobApplication jobApplication;
		String query = "select * from job_applications where id = ?";

		Connection connection = getConnection();
		try (PreparedStatement statement = connection.prepareStatement(query)) {
			statement.setLong(1, id);

			try (ResultSet resultSet = statement.executeQuery()) {
				if (resultSet.next()) {
					jobApplication = jobApplicationMapper.toEntity(resultSet);
				} else {
					throw new JobApplicationNotFoundException("Job Application with id " + id + " not found");
				}
			}
		} finally {
			releaseConnection(connection);
		}

		return jobApplication;
	}

	public List<JobApplication> findAll() throws SQLException {
		List<JobApplication> jobApplications = new ArrayList<>();
		String query = "select * from job_applications";

		Connection connection = getConnection();
		try (Statement statement = connection.createStatement();
			 ResultSet resultSet = statement.executeQuery(query)) {
			while (resultSet.next()) {
				jobApplications.add(jobApplicationMapper.toEntity(resultSet));
			}
		} finally {
			releaseConnection(connection);
		}

		return jobApplications;
	}

	public List<JobApplication> findAllByJobIdExcept(Long applicationId) throws SQLException {
		List<JobApplication> result = new ArrayList<>();
		String query = "select * from job_applications ja " +
				"where ja.job_id = ( " +
				"    select ja2.job_id from job_applications ja2 where ja2.id = ? " +
				") and ja.id != ?";

		Connection connection = getConnection();
		try (PreparedStatement statement = connection.prepareStatement(query)) {
			statement.setLong(1, applicationId);
			statement.setLong(2, applicationId);

			try (ResultSet resultSet = statement.executeQuery()) {
				while (resultSet.next()) {
					result.add(jobApplicationMapper.toEntity(resultSet));
				}
			}
		} finally {
			releaseConnection(connection);
		}

		return result;
	}

	public List<ApplicationPreviewDto> findAllByFreelancerIdPaged(Long freelancerId, int limit, Long offset) throws SQLException {
		List<ApplicationPreviewDto> result = new ArrayList<>();
		String query = "select cj.client_id as client_id, " +
				"    u.name as client_name, " +
				"    cj.id as job_id, " +
				"    cj.title as job_title, " +
				"	 cj.job_type as job_type, " +
				"    ja.id as application_id, " +
				"    ja.created_at as application_created_at, " +
				"    ja.proposed_price as application_proposed_price, " +
				"    ja.status as application_status " +
				"from job_applications ja " +
				"join client_jobs cj on ja.job_id = cj.id " +
				"join users u on u.id = cj.client_id " +
				"where ja.freelancer_id = ? " +
				"order by ja.created_at desc " +
				"limit ? offset ?";

		Connection connection = getConnection();
		try (PreparedStatement statement = connection.prepareStatement(query)) {
			statement.setLong(1, freelancerId);
			statement.setInt(2, limit);
			statement.setLong(3, offset);

			try (ResultSet resultSet = statement.executeQuery()) {
				while (resultSet.next()) {
					result.add(jobApplicationMapper.toApplicationPreviewDto(resultSet));
				}
			}
		} finally {
			releaseConnection(connection);
		}

		return result;
	}

	public Map<JobSummaryDto, List<ApplicantPreviewDto>> findJobsWithApplicantsByClientId(Long clientId) throws SQLException {
		Map<Long, JobSummaryDto> jobsById = new LinkedHashMap<>();
		Map<Long, List<ApplicantPreviewDto>> applicantsByJobId = new LinkedHashMap<>();
		String query = "select cj.id as job_id, " +
				"       cj.title as job_title, " +
				"       cj.status as job_status, " +
				"       cj.created_at as job_created_at, " +
				"       cj.budget as job_budget, " +
				"       cj.job_type as job_type, " +
				"       u.id as applicant_id, " +
				"       u.name as applicant_name, " +
				"       ja.id as application_id, " +
				"       ja.cover_letter as cover_letter, " +
				"       ja.proposed_price as proposed_price, " +
				"		ja.status as application_status " +
				"from client_jobs cj " +
				"left join job_applications ja on cj.id = ja.job_id " +
				"left join users u on u.id = ja.freelancer_id " +
				"where cj.client_id = ? " +
				"order by ja.created_at desc";

		Connection connection = getConnection();
		try (PreparedStatement statement = connection.prepareStatement(query)) {
			statement.setLong(1, clientId);

			try (ResultSet resultSet = statement.executeQuery()) {
				while (resultSet.next()) {
					Long jobId = resultSet.getLong("job_id");

					JobSummaryDto job = jobApplicationMapper.toJobSummaryDto(resultSet);
					jobsById.putIfAbsent(jobId, job);

					Long applicationId = resultSet.getLong("application_id");
					if (!resultSet.wasNull()) {
						ApplicantPreviewDto applicant = jobApplicationMapper.toApplicantPreviewDto(resultSet);
						applicantsByJobId
								.computeIfAbsent(jobId, id -> new ArrayList<>())
								.add(applicant);
					} else {
						applicantsByJobId.putIfAbsent(jobId, new ArrayList<>());
					}
				}
			}
		} finally {
			releaseConnection(connection);
		}

		Map<JobSummaryDto, List<ApplicantPreviewDto>> result = new LinkedHashMap<>();
		jobsById.forEach((jobId, job) -> result.put(job, applicantsByJobId.get(jobId)));

		return result;
	}

	public List<JobApplication> findAllByJobId(Long jobId) throws SQLException {
		List<JobApplication> jobApplications = new ArrayList<>();
		String query = "select * from job_applications where job_id = ?";

		Connection connection = getConnection();
		try (PreparedStatement statement = connection.prepareStatement(query)) {
			statement.setLong(1, jobId);

			try (ResultSet resultSet = statement.executeQuery()) {
				while (resultSet.next()) {
					jobApplications.add(jobApplicationMapper.toEntity(resultSet));
				}
			}
		} finally {
			releaseConnection(connection);
		}

		return jobApplications;
	}

	public JobApplication save(JobApplication jobApplication) throws SQLException {
		String query = "insert into job_applications (job_id, freelancer_id, cover_letter, proposed_price, status) " +
				"values (?, ?, ?, ?, ?)";

		Connection connection = getConnection();
		try (PreparedStatement statement = connection.prepareStatement(query, Statement.RETURN_GENERATED_KEYS)) {
			statement.setLong(1, jobApplication.getJobId());
			statement.setLong(2, jobApplication.getFreelancerId());
			statement.setString(3, jobApplication.getCoverLetter());
			statement.setBigDecimal(4, jobApplication.getProposedPrice());
			statement.setString(5, jobApplication.getStatus().name());

			statement.executeUpdate();

			try (ResultSet resultSet = statement.getGeneratedKeys()) {
				if (resultSet.next()) {
					jobApplication.setId(resultSet.getLong(1));
				} else {
					throw new JobApplicationCreationException("Creating job application failed, no id obtained");
				}
			}
		} finally {
			releaseConnection(connection);
		}

		return jobApplication;
	}

	public void updateStatus(Long applicationId, SubmissionStatus status) throws SQLException {
		String query = "update job_applications ja " +
				"set status = ? " +
				"where ja.id = ?";

		Connection connection = getConnection();
		try (PreparedStatement statement = connection.prepareStatement(query)) {
			statement.setString(1, status.name());
			statement.setLong(2, applicationId);

			int rowsAffected = statement.executeUpdate();
			if (rowsAffected == 0) {
				throw new JobApplicationUpdateException("Updating job application failed, no rows affected");
			}
		} finally {
			releaseConnection(connection);
		}
	}

	public void updateStatusByJobIdExcept(Long jobId, Long applicationId, SubmissionStatus status) throws SQLException {
		String query = "update job_applications " +
				"set status = ? " +
				"where job_id = ? and id != ?";

		Connection connection = getConnection();
		try (PreparedStatement statement = connection.prepareStatement(query)) {
			statement.setString(1, status.name());
			statement.setLong(2, jobId);
			statement.setLong(3, applicationId);

			statement.executeUpdate();
		} finally {
			releaseConnection(connection);
		}
	}

	public JobApplication update(JobApplication jobApplication) throws SQLException {
		String query = "update job_applications " +
				"set cover_letter = ?, proposed_price = ?, status = ? " +
				"where id = ?";

		Connection connection = getConnection();
		try (PreparedStatement statement = connection.prepareStatement(query)) {
			statement.setString(1, jobApplication.getCoverLetter());
			statement.setBigDecimal(2, jobApplication.getProposedPrice());
			statement.setString(3, jobApplication.getStatus().name());
			statement.setLong(4, jobApplication.getId());

			int rowsAffected = statement.executeUpdate();

			if (rowsAffected == 0) {
				throw new JobApplicationUpdateException("Updating job application failed, no rows affected");
			}
		} finally {
			releaseConnection(connection);
		}

		return jobApplication;
	}

	public void delete(Long id) throws SQLException {
		String query = "delete from job_applications where id = ?";

		Connection connection = getConnection();
		try (PreparedStatement statement = connection.prepareStatement(query)) {
			statement.setLong(1, id);

			if (statement.executeUpdate() == 0) {
				throw new JobApplicationNotFoundException("Deleting job application with id " + id + " not found");
			}
		} finally {
			releaseConnection(connection);
		}
	}

}

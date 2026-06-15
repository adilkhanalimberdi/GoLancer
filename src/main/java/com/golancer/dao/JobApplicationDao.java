package com.golancer.dao;

import com.golancer.data.enums.SubmissionStatus;
import com.golancer.data.model.JobApplication;
import com.golancer.exception.jobApplication.JobApplicationCreationException;
import com.golancer.exception.jobApplication.JobApplicationNotFoundException;
import com.golancer.exception.jobApplication.JobApplicationUpdateException;
import com.golancer.mapper.JobApplicationMapper;
import org.springframework.stereotype.Repository;

import javax.sql.DataSource;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

@Repository
public class JobApplicationDao extends BaseDao {

	private final JobApplicationMapper jobApplicationMapper;

	public JobApplicationDao(DataSource dataSource, JobApplicationMapper jobApplicationMapper) {
		super(dataSource);
		this.jobApplicationMapper = jobApplicationMapper;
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
				JobApplication jobApplication = JobApplication.builder()
						.id(resultSet.getLong("id"))
						.jobId(resultSet.getLong("job_id"))
						.freelancerId(resultSet.getLong("freelancer_id"))
						.coverLetter(resultSet.getString("cover_letter"))
						.purposedPrice(resultSet.getBigDecimal("purposed_price"))
						.status(SubmissionStatus.valueOf(resultSet.getString("status")))
						.createdAt(resultSet.getTimestamp("created_at"))
						.build();
				jobApplications.add(jobApplication);
			}
		} finally {
			releaseConnection(connection);
		}

		return jobApplications;
	}

	public JobApplication save(JobApplication jobApplication) throws SQLException {
		String query = "insert into job_applications (job_id, freelancer_id, cover_letter, purposed_price, status) " +
				"values (?, ?, ?, ?, ?)";

		Connection connection = getConnection();
		try (PreparedStatement statement = connection.prepareStatement(query, Statement.RETURN_GENERATED_KEYS)) {
			statement.setLong(1, jobApplication.getJobId());
			statement.setLong(2, jobApplication.getFreelancerId());
			statement.setString(3, jobApplication.getCoverLetter());
			statement.setBigDecimal(4, jobApplication.getPurposedPrice());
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

	public JobApplication update(JobApplication jobApplication) throws SQLException {
		String query = "update job_applications " +
				"set cover_letter = ?, purposed_price = ?, status = ? " +
				"where id = ?";

		Connection connection = getConnection();
		try (PreparedStatement statement = connection.prepareStatement(query)) {
			statement.setString(1, jobApplication.getCoverLetter());
			statement.setBigDecimal(2, jobApplication.getPurposedPrice());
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

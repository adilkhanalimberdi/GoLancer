package com.golancer.dao;

import com.golancer.data.enums.SubmissionStatus;
import com.golancer.data.model.JobApplication;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Repository;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

@Repository
@AllArgsConstructor
public class JobApplicationDao {

	private final DataSource dataSource;

	public List<JobApplication> findAll() throws SQLException {
		List<JobApplication> jobApplications = new ArrayList<>();
		String query = "select * from job_applications";

		try (Connection connection = dataSource.getConnection();
			 Statement statement = connection.createStatement();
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
		}

		return jobApplications;
	}

}

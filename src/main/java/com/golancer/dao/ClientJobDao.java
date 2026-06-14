package com.golancer.dao;

import com.golancer.data.enums.ExperienceLevel;
import com.golancer.data.enums.JobStatus;
import com.golancer.data.enums.JobType;
import com.golancer.data.enums.Language;
import com.golancer.data.model.ClientJob;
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
public class ClientJobDao {

	private final DataSource dataSource;

	public List<ClientJob> findAll() throws SQLException {
		List<ClientJob> clientJobs = new ArrayList<>();
		String query = "select * from client_jobs";

		try (Connection connection = dataSource.getConnection();
			 Statement statement = connection.createStatement();
			 ResultSet resultSet = statement.executeQuery(query)) {
			while (resultSet.next()) {
				ClientJob clientJob = ClientJob.builder()
						.id(resultSet.getLong("id"))
						.title(resultSet.getString("title"))
						.description(resultSet.getString("description"))
						.clientId(resultSet.getLong("client_id"))
						.jobType(JobType.valueOf(resultSet.getString("job_type")))
						.experienceLevel(ExperienceLevel.valueOf(resultSet.getString("experience_level")))
						.budget(resultSet.getBigDecimal("budget"))
						.status(JobStatus.valueOf(resultSet.getString("status")))
						.createdAt(resultSet.getTimestamp("created_at"))
						.language(Language.valueOf(resultSet.getString("language")))
						.build();
				clientJobs.add(clientJob);
			}
		}

		return clientJobs;
	}

}

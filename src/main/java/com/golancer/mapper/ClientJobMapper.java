package com.golancer.mapper;

import com.golancer.data.enums.ExperienceLevel;
import com.golancer.data.enums.JobStatus;
import com.golancer.data.enums.JobType;
import com.golancer.data.enums.Language;
import com.golancer.data.model.ClientJob;
import com.golancer.dto.clientJob.JobPreviewDto;
import org.springframework.stereotype.Component;

import java.sql.ResultSet;
import java.sql.SQLException;

@Component
public class ClientJobMapper {

	public ClientJob toEntity(ResultSet resultSet) throws SQLException {
		return ClientJob.builder()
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
	}

	public JobPreviewDto toJobPreviewDto(ResultSet resultSet) throws SQLException {
		return new JobPreviewDto(
				resultSet.getLong("id"),
				resultSet.getString("title"),
				resultSet.getString("description"),
				JobType.valueOf(resultSet.getString("job_type")),
				ExperienceLevel.valueOf(resultSet.getString("experience_level")),
				resultSet.getBigDecimal("budget"),
				JobStatus.valueOf(resultSet.getString("status")),
				resultSet.getTimestamp("created_at"),
				Language.valueOf(resultSet.getString("language"))
		);
	}

}

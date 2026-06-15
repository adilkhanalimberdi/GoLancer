package com.golancer.mapper;

import com.golancer.data.enums.SubmissionStatus;
import com.golancer.data.model.JobApplication;
import org.springframework.stereotype.Component;

import java.sql.ResultSet;
import java.sql.SQLException;

@Component
public class JobApplicationMapper {

	public JobApplication toEntity(ResultSet resultSet) throws SQLException {
		return JobApplication.builder()
				.id(resultSet.getLong("id"))
				.jobId(resultSet.getLong(("job_id")))
				.freelancerId(resultSet.getLong("freelancer_id"))
				.coverLetter(resultSet.getString("cover_letter"))
				.purposedPrice(resultSet.getBigDecimal("purposed_price"))
				.status(SubmissionStatus.valueOf(resultSet.getString("status")))
				.createdAt(resultSet.getTimestamp("created_at"))
				.build();
	}

}

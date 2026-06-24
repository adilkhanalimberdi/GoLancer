package com.golancer.mapper;

import com.golancer.data.enums.JobStatus;
import com.golancer.data.enums.JobType;
import com.golancer.data.enums.SubmissionStatus;
import com.golancer.data.model.JobApplication;
import com.golancer.dto.jobApplication.ApplicantPreviewDto;
import com.golancer.dto.clientJob.JobSummaryDto;
import com.golancer.dto.jobApplication.ApplicationPreviewDto;
import org.springframework.stereotype.Component;

import java.sql.ResultSet;
import java.sql.SQLException;

@Component
public class JobApplicationMapper {

	public JobApplication toEntity(ResultSet resultSet) throws SQLException {
		return JobApplication.builder()
				.id(resultSet.getLong("id"))
				.jobId(resultSet.getLong("job_id"))
				.freelancerId(resultSet.getLong("freelancer_id"))
				.coverLetter(resultSet.getString("cover_letter"))
				.proposedPrice(resultSet.getBigDecimal("proposed_price"))
				.status(SubmissionStatus.valueOf(resultSet.getString("status")))
				.createdAt(resultSet.getTimestamp("created_at"))
				.build();
	}

	public JobSummaryDto toJobSummaryDto(ResultSet resultSet) throws SQLException {
		return new JobSummaryDto(
				resultSet.getLong("job_id"),
				resultSet.getString("job_title"),
				JobStatus.valueOf(resultSet.getString("job_status")),
				resultSet.getTimestamp("job_created_at"),
				resultSet.getBigDecimal("job_budget"),
				JobType.valueOf(resultSet.getString("job_type"))
		);
	}

	public ApplicantPreviewDto toApplicantPreviewDto(ResultSet resultSet) throws SQLException {
		return new ApplicantPreviewDto(
				resultSet.getLong("applicant_id"),
				resultSet.getString("applicant_name"),
				resultSet.getLong("application_id"),
				resultSet.getString("cover_letter"),
				resultSet.getBigDecimal("proposed_price"),
				SubmissionStatus.valueOf(resultSet.getString("application_status"))
		);
	}

	public ApplicationPreviewDto toApplicationPreviewDto(ResultSet resultSet) throws SQLException {
		return new ApplicationPreviewDto(
				resultSet.getLong("client_id"),
				resultSet.getString("client_name"),
				resultSet.getLong("job_id"),
				resultSet.getString("job_title"),
				JobType.valueOf(resultSet.getString("job_type")),
				resultSet.getLong("application_id"),
				resultSet.getTimestamp("application_created_at"),
				resultSet.getBigDecimal("application_proposed_price"),
				SubmissionStatus.valueOf(resultSet.getString("application_status"))
		);
	}

}

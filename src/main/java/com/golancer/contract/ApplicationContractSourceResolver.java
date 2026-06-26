package com.golancer.contract;

import com.golancer.data.enums.JobType;
import com.golancer.data.enums.SourceType;
import com.golancer.data.model.ClientJob;
import com.golancer.data.model.JobApplication;
import com.golancer.dto.contract.ContractSourceInfo;
import com.golancer.service.ClientJobService;
import com.golancer.service.JobApplicationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Strategy implementation resolving contract source details compiled from an explicit job application context.
 */
@Component
@RequiredArgsConstructor
public class ApplicationContractSourceResolver implements ContractSourceResolver {

	private final JobApplicationService jobApplicationService;
	private final ClientJobService clientJobService;

	@Override
	public SourceType getSourceType() {
		return SourceType.APPLICATION;
	}

	@Override
	public ContractSourceInfo resolve(Long sourceId) {
		JobApplication application = jobApplicationService.getJobApplication(sourceId);
		ClientJob job = clientJobService.getClientJob(application.getJobId());

		return new ContractSourceInfo(
				job.getTitle(),
				job.getJobType(),
				job.getJobType() == JobType.HOURLY_RATE ? job.getBudget() : null
		);
	}

}
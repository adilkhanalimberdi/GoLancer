package com.golancer.service;

import com.golancer.dto.contract.ContractSourceInfo;
import com.golancer.contract.ContractSourceResolver;
import com.golancer.contract.ContractSourceResolverFactory;
import com.golancer.dto.contract.ContractSummaryDto;
import com.golancer.dao.ContractDao;
import com.golancer.data.enums.*;
import com.golancer.data.model.*;
import com.golancer.exception.DatabaseException;
import com.golancer.exception.wallet.InsufficientBalanceException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ContractService {

	private final ContractDao contractDao;
	private final ClientJobService clientJobService;
	private final FreelanceOfferService freelanceOfferService;

	private final ContractSourceResolverFactory resolverFactory;
	private final UserService userService;
	private final JobApplicationService jobApplicationService;
	private final WalletService walletService;

	public List<Contract> getContracts() {
		try {
			return contractDao.findAll();
		} catch (SQLException ex) {
			throw new DatabaseException("Failed to retrieve all contracts", ex);
		}
	}

	public List<ContractSummaryDto> getContractsBasedOnRole(Long userId, String filter, UserRole role) {
		return role.equals(UserRole.CLIENT)
				? getContractsForClient(userId, filter)
				: getContractsForFreelancer(userId, filter);
	}

	public List<ContractSummaryDto> getContractsForClient(Long clientId, String filter) {
		List<Contract> contracts = fetchContracts(clientId, parseStatus(filter), true);
		return contracts.stream()
				.map(contract -> toViewDto(contract, true))
				.toList();
	}

	public List<ContractSummaryDto> getContractsForFreelancer(Long freelancerId, String filter) {
		List<Contract> contracts = fetchContracts(freelancerId, parseStatus(filter), false);
		return contracts.stream()
				.map(contract -> toViewDto(contract, false))
				.toList();
	}

	private List<Contract> fetchContracts(Long userId, ContractStatus status, boolean isClient) {
		try {
			return isClient
					? contractDao.findByClientId(userId, status)
					: contractDao.findByFreelancerId(userId, status);
		} catch (SQLException ex) {
			throw new DatabaseException("Failed to retrieve contracts for user " + userId, ex);
		}
	}

	private ContractSummaryDto toViewDto(Contract contract, boolean viewerIsClient) {
		ContractSourceResolver resolver = resolverFactory.getResolver(contract.getSourceType());
		ContractSourceInfo sourceInfo = resolver.resolve(contract.getSourceId());

		Long counterpartyId = viewerIsClient ? contract.getFreelancerId() : contract.getClientId();
		User counterpartyUser = userService.getUser(counterpartyId);
		String counterpartyName = counterpartyUser.getName();
		UserRole counterpartyRole = counterpartyUser.getRole();

		return new ContractSummaryDto(
				contract.getId(), sourceInfo.title(),
				counterpartyId, counterpartyName, counterpartyRole,
				sourceInfo.jobType(), sourceInfo.hourlyRate(),
				contract.getAgreedPrice(), contract.getStatus(), contract.getCreatedAt()
		);
	}

	public ContractStatus parseStatus(String filter) {
		try {
			return ContractStatus.valueOf(filter.toUpperCase());
		} catch (IllegalArgumentException ex) {
			return null;
		}
	}

	@Transactional(rollbackFor = Exception.class)
	public void hireFreelancer(Long applicationId, Long clientId) {
		JobApplication application = jobApplicationService.getJobApplication(applicationId);
		ClientJob job = clientJobService.getClientJob(application.getJobId());

		if (!job.getClientId().equals(clientId)) {
			throw new AccessDeniedException("You are not allowed to hire this job");
		}

		if (application.getStatus() != SubmissionStatus.PENDING) {
			throw new IllegalStateException("Application is not pending and cannot be accepted");
		}

		if (job.getStatus() != JobStatus.OPEN) {
			throw new IllegalStateException("Job is no longer open");
		}

		Wallet wallet = walletService.getWalletOrThrow(clientId);
		if (wallet.getBalance().compareTo(application.getProposedPrice()) < 0) {
			throw new InsufficientBalanceException("Client have not enough money");
		}

		jobApplicationService.acceptApplication(applicationId);
		clientJobService.changeStatus(job.getId(), JobStatus.IN_PROGRESS);
		jobApplicationService.rejectOtherApplications(application.getJobId(), applicationId);

		createContractFromClient(application, application.getProposedPrice());
	}

	private void createContract(Contract contract) {
		try {
			contractDao.save(contract);
		} catch (SQLException ex) {
			throw new DatabaseException("Failed to create contract", ex);
		}
	}

	// Client clicks to hire button, and accepts freelancers application
	@Transactional(rollbackFor = Exception.class)
	public void createContractFromClient(JobApplication application, BigDecimal agreedPrice) {
		ClientJob job = clientJobService.getClientJob(application.getJobId());

		walletService.transferMoney(job.getClientId(), application.getFreelancerId(), agreedPrice);

		Contract contract = Contract.builder()
				.sourceType(SourceType.APPLICATION)
				.sourceId(application.getId())
				.clientId(job.getClientId())
				.freelancerId(application.getFreelancerId())
				.agreedPrice(agreedPrice)
				.status(ContractStatus.IN_PROGRESS)
				.build();

		createContract(contract);
	}

	// Freelancer clicks to confirm button, and accepts clients order
	@Transactional(rollbackFor = Exception.class)
	public void createContractFromFreelancer(OfferOrder order, Integer estimatedHours) {
		FreelanceOffer offer = freelanceOfferService.getFreelanceOffer(order.getOfferId());
		BigDecimal totalPrice = offer.getHourlyRate().multiply(BigDecimal.valueOf(estimatedHours));

		walletService.transferMoney(order.getClientId(), offer.getFreelancerId(), totalPrice);

		Contract contract = Contract.builder()
				.sourceType(SourceType.ORDER)
				.sourceId(order.getId())
				.clientId(order.getClientId())
				.freelancerId(offer.getFreelancerId())
				.agreedPrice(totalPrice)
				.status(ContractStatus.IN_PROGRESS)
				.build();

		createContract(contract);
	}

}

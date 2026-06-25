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
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;

/**
 * Core service orchestration layer governing lifecycle contracts between clients and freelancers.
 * Manages hiring workflows, transactional payments via wallet structures, and dynamic contract source resolution.
 */
@Slf4j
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

	/**
	 * Resolves and fetches contracts filtered by status based on the calling user's system security role.
	 *
	 * @param userId the requesting user database ID
	 * @param filter string status specification to filter by
	 * @param role   the active {@link UserRole} determining the querying perspective
	 * @return a {@link List} containing transformed {@link ContractSummaryDto} items
	 */
	public List<ContractSummaryDto> getContractsBasedOnRole(Long userId, String filter, UserRole role) {
		return role.equals(UserRole.CLIENT)
				? getContractsForClient(userId, filter)
				: getContractsForFreelancer(userId, filter);
	}

	/**
	 * Gathers a historical contract collection explicitly compiled from a client viewpoint.
	 *
	 * @param clientId unique reference ID of the client owner
	 * @param filter   text string mapping out the desired state filter
	 * @return a list tracking client counterparties and contract values
	 */
	public List<ContractSummaryDto> getContractsForClient(Long clientId, String filter) {
		List<Contract> contracts = fetchContracts(clientId, parseStatus(filter), true);
		return contracts.stream()
				.map(contract -> toViewDto(contract, true))
				.toList();
	}

	/**
	 * Gathers a historical contract collection explicitly compiled from a freelancer viewpoint.
	 *
	 * @param freelancerId unique reference ID of the freelancer owner
	 * @param filter       text string mapping out the desired state filter
	 * @return a list tracking freelancer counterparties and contract values
	 */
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
			log.error("Database error while retrieving contracts map list for user context Id: {}, clientMode: {}", userId, isClient, ex);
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

	/**
	 * Translates alphanumeric string input entries safely into precise {@link ContractStatus} states.
	 *
	 * @param filter text filter definition
	 * @return matched enum instance, or null if parameter formatting breaks constraints
	 */
	public ContractStatus parseStatus(String filter) {
		if (filter == null) return null;
		try {
			return ContractStatus.valueOf(filter.toUpperCase());
		} catch (IllegalArgumentException ex) {
			log.warn("Contract status translation fallback parsed a null reference for token string: {}", filter);
			return null;
		}
	}

	/**
	 * Executes the absolute client selection choice workflow to secure a freelancer's bid,
	 * transfers locked milestones finances, and auto-rejects parallel applicants.
	 *
	 * @param applicationId targeted unique freelancer submission id tracker
	 * @param clientId      active hiring entity client account id
	 * @throws AccessDeniedException        if client authentication doesn't map directly to the parent job owner
	 * @throws IllegalStateException         if submission state isn't PENDING or vacancy isn't OPEN
	 * @throws InsufficientBalanceException if billing balances fail to cover target budget allocations
	 * @throws DatabaseException            if database update triggers fail
	 */
	@Transactional(rollbackFor = Exception.class)
	public void hireFreelancer(Long applicationId, Long clientId) {
		log.info("Client Id {} is attempting to finalize hire process on Application Id {}", clientId, applicationId);

		JobApplication application = jobApplicationService.getJobApplication(applicationId);
		ClientJob job = clientJobService.getClientJob(application.getJobId());

		if (!job.getClientId().equals(clientId)) {
			log.warn("Security rejection: Client Id {} tried to modify job listing owned by Client Id {}", clientId, job.getClientId());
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
			log.warn("Hiring blocked: Client Id {} balance {} is insufficient for bid amount {}", clientId, wallet.getBalance(), application.getProposedPrice());
			throw new InsufficientBalanceException("Client have not enough money");
		}

		jobApplicationService.acceptApplication(applicationId);
		clientJobService.changeStatus(job.getId(), JobStatus.IN_PROGRESS);
		jobApplicationService.rejectOtherApplications(application.getJobId(), applicationId);

		createContractFromClient(application, application.getProposedPrice());
		log.info("Hiring sequence fully complete. Job Id {} shifted to IN_PROGRESS under active contract parameters.", job.getId());
	}

	private void createContract(Contract contract) {
		try {
			contractDao.save(contract);
		} catch (SQLException ex) {
			log.error("Database error while registering parent contract structural entities", ex);
			throw new DatabaseException("Failed to create contract", ex);
		}
	}

	/**
	 * Generates a concrete contractual relationship tied to an incoming job application submission and completes initial funding shifts.
	 *
	 * @param application targeted job response source blueprint
	 * @param agreedPrice verified transaction payment parameter scale balance
	 */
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
		log.info("Contract compiled via APPLICATION entity map frame for Client Id {} and Freelancer Id {}", job.getClientId(), application.getFreelancerId());
	}

	/**
	 * Generates a structural platform contract directly initialized via a direct gig offer order purchase assignment.
	 *
	 * @param order          incoming purchase order profile mapping definitions
	 * @param estimatedHours baseline scope calculation matrix values
	 */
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
		log.info("Contract compiled via direct ORDER entity context for Client Id {} and Freelancer Id {}", order.getClientId(), offer.getFreelancerId());
	}

}

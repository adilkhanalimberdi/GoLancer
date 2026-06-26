package com.golancer.service;

import com.golancer.contract.ContractSourceResolver;
import com.golancer.contract.ContractSourceResolverFactory;
import com.golancer.dao.ContractDao;
import com.golancer.data.enums.*;
import com.golancer.data.model.*;
import com.golancer.dto.contract.ContractSourceInfo;
import com.golancer.dto.contract.ContractSummaryDto;
import com.golancer.exception.DatabaseException;
import com.golancer.exception.wallet.InsufficientBalanceException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ContractServiceTest {

	@Mock
	private ContractDao contractDao;

	@Mock
	private ClientJobService clientJobService;

	@Mock
	private FreelanceOfferService freelanceOfferService;

	@Mock
	private ContractSourceResolverFactory resolverFactory;

	@Mock
	private UserService userService;

	@Mock
	private JobApplicationService jobApplicationService;

	@Mock
	private WalletService walletService;

	@InjectMocks
	private ContractService contractService;

	private Contract testContract;
	private JobApplication testApplication;
	private ClientJob testJob;
	private FreelanceOffer testOffer;
	private Wallet testWallet;
	private User testUser;

	@BeforeEach
	void setUp() {
		testContract = Contract.builder()
				.id(1L)
				.sourceType(SourceType.APPLICATION)
				.sourceId(100L)
				.clientId(10L)
				.freelancerId(20L)
				.agreedPrice(BigDecimal.valueOf(500))
				.status(ContractStatus.IN_PROGRESS)
				.build();

		testApplication = JobApplication.builder()
				.id(100L)
				.jobId(50L)
				.freelancerId(20L)
				.proposedPrice(BigDecimal.valueOf(500))
				.status(SubmissionStatus.PENDING)
				.build();

		testJob = ClientJob.builder()
				.id(50L)
				.clientId(10L)
				.status(JobStatus.OPEN)
				.budget(BigDecimal.valueOf(1000))
				.build();

		testOffer = FreelanceOffer.builder()
				.id(200L)
				.freelancerId(20L)
				.title("Java Developer")
				.hourlyRate(BigDecimal.valueOf(50))
				.build();

		testWallet = Wallet.builder()
				.id(1L)
				.userId(10L)
				.balance(BigDecimal.valueOf(1000))
				.build();

		testUser = User.builder()
				.id(20L)
				.name("John")
				.role(UserRole.FREELANCER)
				.isActive(true)
				.build();
	}

	// ─── parseStatus ──────────────────────────────────────────────────

	@Test
	void parseStatus_whenValidStatus_returnsContractStatus() {
		assertThat(contractService.parseStatus("IN_PROGRESS"))
				.isEqualTo(ContractStatus.IN_PROGRESS);
	}

	@Test
	void parseStatus_whenInvalidStatus_returnsNull() {
		assertThat(contractService.parseStatus("INVALID")).isNull();
	}

	@Test
	void parseStatus_whenLowerCase_returnsContractStatus() {
		assertThat(contractService.parseStatus("completed"))
				.isEqualTo(ContractStatus.COMPLETED);
	}

	// ─── getContractsBasedOnRole ──────────────────────────────────────

	@Test
	void getContractsBasedOnRole_whenClient_callsGetContractsForClient() throws SQLException {
		ContractSourceResolver resolver = mock(ContractSourceResolver.class);
		ContractSourceInfo sourceInfo = new ContractSourceInfo(
				"Job Title", JobType.FIXED_PRICE, null);

		when(contractDao.findByClientId(10L, null)).thenReturn(List.of(testContract));
		when(resolverFactory.getResolver(SourceType.APPLICATION)).thenReturn(resolver);
		when(resolver.resolve(100L)).thenReturn(sourceInfo);
		when(userService.getUser(20L)).thenReturn(testUser);

		List<ContractSummaryDto> result =
				contractService.getContractsBasedOnRole(10L, "invalid", UserRole.CLIENT);

		assertThat(result).hasSize(1);
		verify(contractDao).findByClientId(10L, null);
		verify(contractDao, never()).findByFreelancerId(anyLong(), any());
	}

	@Test
	void getContractsBasedOnRole_whenFreelancer_callsGetContractsForFreelancer() throws SQLException {
		ContractSourceResolver resolver = mock(ContractSourceResolver.class);
		ContractSourceInfo sourceInfo = new ContractSourceInfo(
				"Job Title", JobType.FIXED_PRICE, null);

		when(contractDao.findByFreelancerId(20L, null)).thenReturn(List.of(testContract));
		when(resolverFactory.getResolver(SourceType.APPLICATION)).thenReturn(resolver);
		when(resolver.resolve(100L)).thenReturn(sourceInfo);
		when(userService.getUser(10L)).thenReturn(testUser);

		List<ContractSummaryDto> result =
				contractService.getContractsBasedOnRole(20L, "invalid", UserRole.FREELANCER);

		assertThat(result).hasSize(1);
		verify(contractDao).findByFreelancerId(20L, null);
		verify(contractDao, never()).findByClientId(anyLong(), any());
	}

	// ─── getContractsForClient ────────────────────────────────────────

	@Test
	void getContractsForClient_whenContractsExist_returnsMappedDtos() throws SQLException {
		ContractSourceResolver resolver = mock(ContractSourceResolver.class);
		ContractSourceInfo sourceInfo = new ContractSourceInfo(
				"Job Title", JobType.FIXED_PRICE, null);

		when(contractDao.findByClientId(10L, ContractStatus.IN_PROGRESS))
				.thenReturn(List.of(testContract));
		when(resolverFactory.getResolver(SourceType.APPLICATION)).thenReturn(resolver);
		when(resolver.resolve(100L)).thenReturn(sourceInfo);
		when(userService.getUser(20L)).thenReturn(testUser);

		List<ContractSummaryDto> result =
				contractService.getContractsForClient(10L, "IN_PROGRESS");

		assertThat(result).hasSize(1);
		assertThat(result.getFirst().title()).isEqualTo("Job Title");
		assertThat(result.getFirst().counterpartyId()).isEqualTo(20L);
		assertThat(result.getFirst().counterpartyRole()).isEqualTo(UserRole.FREELANCER);
	}

	@Test
	void getContractsForClient_whenNoContracts_returnsEmptyList() throws SQLException {
		when(contractDao.findByClientId(10L, null)).thenReturn(List.of());

		List<ContractSummaryDto> result =
				contractService.getContractsForClient(10L, "INVALID");

		assertThat(result).isEmpty();
	}

	@Test
	void getContractsForClient_whenDaoThrows_throwsDatabaseException() throws SQLException {
		when(contractDao.findByClientId(anyLong(), any())).thenThrow(new SQLException());

		assertThatThrownBy(() -> contractService.getContractsForClient(10L, "IN_PROGRESS"))
				.isInstanceOf(DatabaseException.class);
	}

	// ─── hireFreelancer ───────────────────────────────────────────────

	@Test
	void hireFreelancer_whenValid_executesFullHireFlow() {
		when(jobApplicationService.getJobApplication(100L)).thenReturn(testApplication);
		when(clientJobService.getClientJob(50L)).thenReturn(testJob);
		when(walletService.getWalletOrThrow(10L)).thenReturn(testWallet);

		contractService.hireFreelancer(100L, 10L);

		verify(jobApplicationService).acceptApplication(100L);
		verify(clientJobService).changeStatus(50L, JobStatus.IN_PROGRESS);
		verify(jobApplicationService).rejectOtherApplications(50L, 100L);
	}

	@Test
	void hireFreelancer_whenNotClientOfJob_throwsAccessDeniedException() {
		when(jobApplicationService.getJobApplication(100L)).thenReturn(testApplication);
		when(clientJobService.getClientJob(50L)).thenReturn(testJob);

		// clientId=99 не является владельцем job (clientId=10)
		assertThatThrownBy(() -> contractService.hireFreelancer(100L, 99L))
				.isInstanceOf(AccessDeniedException.class);
	}

	@Test
	void hireFreelancer_whenApplicationNotPending_throwsIllegalStateException() {
		JobApplication acceptedApp = JobApplication.builder()
				.id(100L).jobId(50L).freelancerId(20L)
				.proposedPrice(BigDecimal.valueOf(500))
				.status(SubmissionStatus.ACCEPTED).build();

		when(jobApplicationService.getJobApplication(100L)).thenReturn(acceptedApp);
		when(clientJobService.getClientJob(50L)).thenReturn(testJob);

		assertThatThrownBy(() -> contractService.hireFreelancer(100L, 10L))
				.isInstanceOf(IllegalStateException.class)
				.hasMessageContaining("pending");
	}

	@Test
	void hireFreelancer_whenJobNotOpen_throwsIllegalStateException() {
		ClientJob closedJob = ClientJob.builder()
				.id(50L).clientId(10L).status(JobStatus.IN_PROGRESS).build();

		when(jobApplicationService.getJobApplication(100L)).thenReturn(testApplication);
		when(clientJobService.getClientJob(50L)).thenReturn(closedJob);

		assertThatThrownBy(() -> contractService.hireFreelancer(100L, 10L))
				.isInstanceOf(IllegalStateException.class)
				.hasMessageContaining("no longer open");
	}

	@Test
	void hireFreelancer_whenInsufficientBalance_throwsInsufficientBalanceException() {
		Wallet poorWallet = Wallet.builder().id(1L).userId(10L)
				.balance(BigDecimal.valueOf(10)).build();

		when(jobApplicationService.getJobApplication(100L)).thenReturn(testApplication);
		when(clientJobService.getClientJob(50L)).thenReturn(testJob);
		when(walletService.getWalletOrThrow(10L)).thenReturn(poorWallet);

		assertThatThrownBy(() -> contractService.hireFreelancer(100L, 10L))
				.isInstanceOf(InsufficientBalanceException.class);
	}

	// ─── createContractFromClient ─────────────────────────────────────

	@Test
	void createContractFromClient_whenValid_transfersMoneyAndSavesContract() throws SQLException {
		when(clientJobService.getClientJob(50L)).thenReturn(testJob);

		contractService.createContractFromClient(testApplication, BigDecimal.valueOf(500));

		verify(walletService).transferMoney(10L, 20L, BigDecimal.valueOf(500));
		verify(contractDao).save(argThat(c ->
				c.getSourceType() == SourceType.APPLICATION &&
						c.getSourceId().equals(100L) &&
						c.getClientId().equals(10L) &&
						c.getFreelancerId().equals(20L) &&
						c.getAgreedPrice().compareTo(BigDecimal.valueOf(500)) == 0 &&
						c.getStatus() == ContractStatus.IN_PROGRESS
		));
	}

	@Test
	void createContractFromClient_whenDaoThrows_throwsDatabaseException() throws SQLException {
		when(clientJobService.getClientJob(50L)).thenReturn(testJob);
		when(contractDao.save(any())).thenThrow(new SQLException());

		assertThatThrownBy(() ->
				contractService.createContractFromClient(testApplication, BigDecimal.valueOf(500)))
				.isInstanceOf(DatabaseException.class);
	}

	// ─── createContractFromFreelancer ─────────────────────────────────

	@Test
	void createContractFromFreelancer_whenValid_transfersMoneyAndSavesContract() throws SQLException {
		OfferOrder order = OfferOrder.builder()
				.id(1L).offerId(200L).clientId(10L).estimatedHours(5).build();

		when(freelanceOfferService.getFreelanceOffer(200L)).thenReturn(testOffer);

		contractService.createContractFromFreelancer(order, 5);

		// hourlyRate=50, estimatedHours=5, totalPrice=250
		verify(walletService).transferMoney(10L, 20L, BigDecimal.valueOf(250));
		verify(contractDao).save(argThat(c ->
				c.getSourceType() == SourceType.ORDER &&
						c.getClientId().equals(10L) &&
						c.getFreelancerId().equals(20L) &&
						c.getAgreedPrice().compareTo(BigDecimal.valueOf(250)) == 0 &&
						c.getStatus() == ContractStatus.IN_PROGRESS
		));
	}

	@Test
	void createContractFromFreelancer_whenDaoThrows_throwsDatabaseException() throws SQLException {
		OfferOrder order = OfferOrder.builder()
				.id(1L).offerId(200L).clientId(10L).estimatedHours(5).build();

		when(freelanceOfferService.getFreelanceOffer(200L)).thenReturn(testOffer);
		when(contractDao.save(any())).thenThrow(new SQLException());

		assertThatThrownBy(() -> contractService.createContractFromFreelancer(order, 5))
				.isInstanceOf(DatabaseException.class);
	}

}

package com.golancer.service;

import com.golancer.dao.OfferOrderDao;
import com.golancer.data.enums.OfferStatus;
import com.golancer.data.enums.SubmissionStatus;
import com.golancer.data.model.FreelanceOffer;
import com.golancer.data.model.OfferOrder;
import com.golancer.data.model.PageResult;
import com.golancer.data.model.Wallet;
import com.golancer.dto.freelanceOffer.OfferSummaryDto;
import com.golancer.dto.offerOrder.OrderCustomerPreviewDto;
import com.golancer.dto.offerOrder.OrderPreviewDto;
import com.golancer.exception.DatabaseException;
import com.golancer.exception.offerOrder.OfferOrderNotFoundException;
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
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OfferOrderServiceTest {

	@Mock
	private OfferOrderDao offerOrderDao;

	@Mock
	private ContractService contractService;

	@Mock
	private FreelanceOfferService freelanceOfferService;

	@Mock
	private WalletService walletService;

	@InjectMocks
	private OfferOrderService offerOrderService;

	private OfferOrder testOrder;
	private FreelanceOffer testOffer;
	private Wallet testWallet;

	@BeforeEach
	void setUp() {
		testOrder = OfferOrder.builder()
				.id(1L)
				.offerId(10L)
				.clientId(20L)
				.estimatedHours(5)
				.status(SubmissionStatus.PENDING)
				.build();

		testOffer = FreelanceOffer.builder()
				.id(10L)
				.freelancerId(30L)
				.title("Java Developer")
				.hourlyRate(BigDecimal.valueOf(50))
				.status(OfferStatus.ACTIVE)
				.build();

		testWallet = Wallet.builder()
				.id(1L)
				.userId(20L)
				.balance(BigDecimal.valueOf(1000))
				.build();
	}

	@Test
	void getOrder_whenOrderExists_returnsOrder() throws SQLException {
		when(offerOrderDao.findById(1L)).thenReturn(testOrder);

		OfferOrder result = offerOrderService.getOrder(1L);

		assertThat(result.getId()).isEqualTo(1L);
		assertThat(result.getClientId()).isEqualTo(20L);
	}

	@Test
	void getOrder_whenNotFound_throwsOfferOrderNotFoundException() throws SQLException {
		when(offerOrderDao.findById(1L))
				.thenThrow(new OfferOrderNotFoundException("not found"));

		assertThatThrownBy(() -> offerOrderService.getOrder(1L))
				.isInstanceOf(OfferOrderNotFoundException.class);
	}

	@Test
	void getOrder_whenDaoThrows_throwsDatabaseException() throws SQLException {
		when(offerOrderDao.findById(1L)).thenThrow(new SQLException());

		assertThatThrownBy(() -> offerOrderService.getOrder(1L))
				.isInstanceOf(DatabaseException.class);
	}

	@Test
	void getOrderByOfferAndClient_whenExists_returnsOrder() throws SQLException {
		when(offerOrderDao.findByOfferIdAndClientId(10L, 20L)).thenReturn(testOrder);

		OfferOrder result = offerOrderService.getOrder(10L, 20L);

		assertThat(result.getOfferId()).isEqualTo(10L);
		assertThat(result.getClientId()).isEqualTo(20L);
	}

	@Test
	void getOrderByOfferAndClient_whenNotFound_returnsNull() throws SQLException {
		when(offerOrderDao.findByOfferIdAndClientId(10L, 20L)).thenReturn(null);

		OfferOrder result = offerOrderService.getOrder(10L, 20L);

		assertThat(result).isNull();
	}

	@Test
	void getOrderByOfferAndClient_whenDaoThrows_throwsDatabaseException() throws SQLException {
		when(offerOrderDao.findByOfferIdAndClientId(10L, 20L)).thenThrow(new SQLException());

		assertThatThrownBy(() -> offerOrderService.getOrder(10L, 20L))
				.isInstanceOf(DatabaseException.class);
	}

	@Test
	void getOrderPreviewsByClientId_whenOrdersExist_returnsPageResult() throws SQLException {
		List<OrderPreviewDto> orders = List.of(
				new OrderPreviewDto(10L, "Java Dev", 30L, "John",
						null, 5, BigDecimal.valueOf(250), SubmissionStatus.PENDING)
		);

		when(offerOrderDao.countByClientId(20L)).thenReturn(1L);
		when(offerOrderDao.findAllOrderPreviewsByClientIdPaged(eq(20L), eq(5), anyLong()))
				.thenReturn(orders);

		PageResult<OrderPreviewDto> result =
				offerOrderService.getOrderPreviewsByClientId(20L, 0);

		assertThat(result.getContent()).hasSize(1);
		assertThat(result.getTotalElements()).isEqualTo(1L);
		assertThat(result.getCurrentPage()).isEqualTo(0);
	}

	@Test
	void getOrderPreviewsByClientId_whenNoOrders_returnsEmptyPage() throws SQLException {
		when(offerOrderDao.countByClientId(20L)).thenReturn(0L);
		when(offerOrderDao.findAllOrderPreviewsByClientIdPaged(anyLong(), anyInt(), anyLong()))
				.thenReturn(List.of());

		PageResult<OrderPreviewDto> result =
				offerOrderService.getOrderPreviewsByClientId(20L, 0);

		assertThat(result.getContent()).isEmpty();
		assertThat(result.getTotalPages()).isEqualTo(0);
	}

	@Test
	void getServicesWithCustomersByFreelancerId_whenDataExists_returnsMap() throws SQLException {
		OfferSummaryDto offerDto = new OfferSummaryDto(
				10L, "Java Dev", OfferStatus.ACTIVE,
				BigDecimal.valueOf(50), null
		);
		Map<OfferSummaryDto, List<OrderCustomerPreviewDto>> expected = Map.of(offerDto, List.of());

		when(offerOrderDao.findOffersWithOrdersByFreelancerId(30L)).thenReturn(expected);

		Map<OfferSummaryDto, List<OrderCustomerPreviewDto>> result =
				offerOrderService.getServicesWithCustomersByFreelancerId(30L);

		assertThat(result).hasSize(1);
	}

	@Test
	void getServicesWithCustomersByFreelancerId_whenDaoThrows_throwsDatabaseException() throws SQLException {
		when(offerOrderDao.findOffersWithOrdersByFreelancerId(30L)).thenThrow(new SQLException());

		assertThatThrownBy(() -> offerOrderService.getServicesWithCustomersByFreelancerId(30L))
				.isInstanceOf(DatabaseException.class);
	}

	@Test
	void createOrder_whenValid_savesOrderWithCorrectFields() throws SQLException {
		when(freelanceOfferService.getFreelanceOffer(10L)).thenReturn(testOffer);
		when(walletService.getWalletOrThrow(20L)).thenReturn(testWallet);

		offerOrderService.createOrder(10L, 20L, 5);

		verify(offerOrderDao).save(argThat(order ->
				order.getOfferId().equals(10L) &&
						order.getClientId().equals(20L) &&
						order.getEstimatedHours().equals(5) &&
						order.getStatus() == SubmissionStatus.PENDING
		));
	}

	@Test
	void createOrder_whenInsufficientBalance_throwsInsufficientBalanceException() {
		Wallet poorWallet = Wallet.builder().id(1L).userId(20L)
				.balance(BigDecimal.valueOf(10)).build();

		when(freelanceOfferService.getFreelanceOffer(10L)).thenReturn(testOffer);
		when(walletService.getWalletOrThrow(20L)).thenReturn(poorWallet);

		assertThatThrownBy(() -> offerOrderService.createOrder(10L, 20L, 5))
				.isInstanceOf(InsufficientBalanceException.class);
	}

	@Test
	void createOrder_whenExactBalance_savesOrder() throws SQLException {
		Wallet exactWallet = Wallet.builder().id(1L).userId(20L)
				.balance(BigDecimal.valueOf(250)).build();

		when(freelanceOfferService.getFreelanceOffer(10L)).thenReturn(testOffer);
		when(walletService.getWalletOrThrow(20L)).thenReturn(exactWallet);

		offerOrderService.createOrder(10L, 20L, 5);

		verify(offerOrderDao).save(any());
	}

	@Test
	void createOrder_whenDaoThrows_throwsDatabaseException() throws SQLException {
		when(freelanceOfferService.getFreelanceOffer(10L)).thenReturn(testOffer);
		when(walletService.getWalletOrThrow(20L)).thenReturn(testWallet);
		when(offerOrderDao.save(any())).thenThrow(new SQLException());

		assertThatThrownBy(() -> offerOrderService.createOrder(10L, 20L, 5))
				.isInstanceOf(DatabaseException.class);
	}

	@Test
	void confirmOrder_whenValid_updatesStatusAndCreatesContract() throws SQLException {
		when(offerOrderDao.findById(1L)).thenReturn(testOrder);
		when(freelanceOfferService.getFreelanceOffer(10L)).thenReturn(testOffer);

		offerOrderService.confirmOrder(1L, 30L);

		verify(offerOrderDao).updateStatus(1L, SubmissionStatus.ACCEPTED);
		verify(contractService).createContractFromFreelancer(testOrder, 5);
	}

	@Test
	void confirmOrder_whenOrderNotPending_throwsIllegalStateException() throws SQLException {
		OfferOrder acceptedOrder = OfferOrder.builder()
				.id(1L).offerId(10L).clientId(20L)
				.status(SubmissionStatus.ACCEPTED).build();

		when(offerOrderDao.findById(1L)).thenReturn(acceptedOrder);

		assertThatThrownBy(() -> offerOrderService.confirmOrder(1L, 30L))
				.isInstanceOf(IllegalStateException.class)
				.hasMessageContaining("not pending");
	}

	@Test
	void confirmOrder_whenNotOfferOwner_throwsAccessDeniedException() throws SQLException {
		when(offerOrderDao.findById(1L)).thenReturn(testOrder);
		when(freelanceOfferService.getFreelanceOffer(10L)).thenReturn(testOffer);

		assertThatThrownBy(() -> offerOrderService.confirmOrder(1L, 99L))
				.isInstanceOf(AccessDeniedException.class);
	}

	@Test
	void rejectOrder_whenValid_updatesStatusToRejected() throws SQLException {
		when(offerOrderDao.findById(1L)).thenReturn(testOrder);
		when(freelanceOfferService.getFreelanceOffer(10L)).thenReturn(testOffer);

		offerOrderService.rejectOrder(1L, 30L);

		verify(offerOrderDao).updateStatus(1L, SubmissionStatus.REJECTED);
	}

	@Test
	void rejectOrder_whenOrderNotPending_throwsIllegalStateException() throws SQLException {
		OfferOrder rejectedOrder = OfferOrder.builder()
				.id(1L).offerId(10L)
				.status(SubmissionStatus.REJECTED).build();

		when(offerOrderDao.findById(1L)).thenReturn(rejectedOrder);

		assertThatThrownBy(() -> offerOrderService.rejectOrder(1L, 30L))
				.isInstanceOf(IllegalStateException.class);
	}

	@Test
	void rejectOrder_whenNotOfferOwner_throwsAccessDeniedException() throws SQLException {
		when(offerOrderDao.findById(1L)).thenReturn(testOrder);
		when(freelanceOfferService.getFreelanceOffer(10L)).thenReturn(testOffer);

		assertThatThrownBy(() -> offerOrderService.rejectOrder(1L, 99L))
				.isInstanceOf(AccessDeniedException.class);
	}

}

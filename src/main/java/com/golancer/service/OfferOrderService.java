package com.golancer.service;

import com.golancer.dao.OfferOrderDao;
import com.golancer.data.enums.SubmissionStatus;
import com.golancer.data.model.FreelanceOffer;
import com.golancer.data.model.OfferOrder;
import com.golancer.data.model.PageResult;
import com.golancer.data.model.Wallet;
import com.golancer.dto.freelanceOffer.OfferSummaryDto;
import com.golancer.dto.offerOrder.OrderPreviewDto;
import com.golancer.dto.offerOrder.OrderCustomerPreviewDto;
import com.golancer.exception.DatabaseException;
import com.golancer.exception.offerOrder.OfferOrderNotFoundException;
import com.golancer.exception.wallet.InsufficientBalanceException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class OfferOrderService {

	private final OfferOrderDao offerOrderDao;

	private final ContractService contractService;
	private final FreelanceOfferService freelanceOfferService;
	private final WalletService walletService;

	private static final Integer PAGE_SIZE = 5;

	public OfferOrder getOrder(Long id) {
		try {
			return offerOrderDao.findById(id);
		} catch (SQLException ex) {
			throw new DatabaseException("Failed to retrieve offer order", ex);
		}
	}

	public OfferOrder getOrder(Long offerId, Long clientId) {
		try {
			return Optional.ofNullable(offerOrderDao.findByOfferIdAndClientId(offerId, clientId))
					.orElseThrow(() -> new OfferOrderNotFoundException("Order not found"));
		} catch (SQLException ex) {
			throw new DatabaseException("Failed to retrieve offer order", ex);
		}
	}

	public List<OfferOrder> getOrders() {
		try {
			return offerOrderDao.findAll();
		} catch (SQLException ex) {
			throw new DatabaseException("Failed to retrieve offer orders", ex);
		}
	}

	public PageResult<OrderPreviewDto> getOrderPreviewsByClientId(Long clientId, Integer pageIndex) {
		try {
			long totalElements = offerOrderDao.countByClientId(clientId);

			PageResult.PageMeta meta = PageResult.calculate(totalElements, pageIndex, PAGE_SIZE);

			List<OrderPreviewDto> content = offerOrderDao.findAllOrderPreviewsByClientIdPaged(clientId, PAGE_SIZE, meta.offset());

			return new PageResult<>(content, meta.safePage(), meta.totalPages(), totalElements, PAGE_SIZE);
		} catch (SQLException ex) {
			throw new DatabaseException("Failed to retrieve order previews", ex);
		}
	}

	public Map<OfferSummaryDto, List<OrderCustomerPreviewDto>> getServicesWithCustomersByFreelancerId(Long freelancerId) {
		try {
			return offerOrderDao.findOffersWithOrdersByFreelancerId(freelancerId);
		} catch (SQLException ex) {
			throw new DatabaseException("Failed to retrieve services with their customers", ex);
		}
	}

	private OfferOrder getValidatedPendingOrder(Long orderId, Long freelancerId) {
		OfferOrder order = getOrder(orderId);

		if (order.getStatus() != SubmissionStatus.PENDING) {
			throw new IllegalStateException("Order is not pending");
		}

		FreelanceOffer offer = freelanceOfferService.getFreelanceOffer(order.getOfferId());

		if (!offer.getFreelancerId().equals(freelancerId)) {
			throw new AccessDeniedException("You are not allowed to act on this order");
		}

		return order;
	}

	@Transactional(rollbackFor = Exception.class)
	public void confirmOrder(Long orderId, Long freelancerId) {
		OfferOrder order = getValidatedPendingOrder(orderId, freelancerId);

		try {
			offerOrderDao.updateStatus(orderId, SubmissionStatus.ACCEPTED);
		} catch (SQLException ex) {
			throw new DatabaseException("Failed to update order", ex);
		}

		contractService.createContractFromFreelancer(order, order.getEstimatedHours());
	}

	@Transactional(rollbackFor = Exception.class)
	public void rejectOrder(Long orderId, Long freelancerId) {
		getValidatedPendingOrder(orderId, freelancerId);

		try {
			offerOrderDao.updateStatus(orderId, SubmissionStatus.REJECTED);
		} catch (SQLException ex) {
			throw new DatabaseException("Failed to update order", ex);
		}
	}

	@Transactional(rollbackFor = Exception.class)
	public void createOrder(Long offerId, Long clientId, Integer estimatedHours) {
		FreelanceOffer offer = freelanceOfferService.getFreelanceOffer(offerId);

		BigDecimal totalPrice = offer.getHourlyRate().multiply(BigDecimal.valueOf(estimatedHours));
		Wallet wallet = walletService.getWalletOrThrow(clientId);

		if (wallet.getBalance().compareTo(totalPrice) < 0) {
			throw new InsufficientBalanceException("You do not have enough money");
		}

		OfferOrder order = OfferOrder.builder()
				.offerId(offerId)
				.clientId(clientId)
				.estimatedHours(estimatedHours)
				.status(SubmissionStatus.PENDING)
				.build();

		try {
			offerOrderDao.save(order);
		} catch (SQLException ex) {
			throw new DatabaseException("Failed to save offer order", ex);
		}
	}

}

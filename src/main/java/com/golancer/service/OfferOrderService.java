package com.golancer.service;

import com.golancer.dao.OfferOrderDao;
import com.golancer.data.enums.SubmissionStatus;
import com.golancer.data.model.FreelanceOffer;
import com.golancer.data.model.OfferOrder;
import com.golancer.data.model.PageResult;
import com.golancer.data.model.Wallet;
import com.golancer.dto.MyServicePreviewDto;
import com.golancer.dto.OrderPreviewDto;
import com.golancer.dto.ServiceOrderPreviewDto;
import com.golancer.dto.offerOrder.OfferOrderUpdateDto;
import com.golancer.exception.DatabaseException;
import com.golancer.exception.offerOrder.OfferOrderCreationException;
import com.golancer.exception.offerOrder.OfferOrderNotFoundException;
import com.golancer.exception.user.UserHaveNotEnoughMoneyException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;

@Slf4j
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
			OfferOrder offerOrder = offerOrderDao.findById(id);

			if (offerOrder == null || offerOrder.getId() == null) {
				throw new OfferOrderNotFoundException("offer order not found");
			}

			return offerOrder;
		} catch (SQLException ex) {
			throw new DatabaseException("Failed to retrieve offer order", ex);
		}
	}

	public OfferOrder getOrder(Long offerId, Long clientId) {
		try {
			return offerOrderDao.findByOfferIdAndClientId(offerId, clientId);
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
		Long totalElements;
		List<OrderPreviewDto> orders;

		try {
			totalElements = offerOrderDao.countByClientId(clientId);
		} catch (SQLException ex) {
			throw new DatabaseException("Failed to retrieve order previews", ex);
		}

		int totalPages = (int) Math.ceil((double) totalElements / PAGE_SIZE);
		int safePage = Math.max(0, Math.min(pageIndex, Math.max(totalPages - 1, 0)));
		Long offset = (long) safePage * PAGE_SIZE;

		try {
			orders = offerOrderDao.findAllOrderPreviewsByClientIdPaged(clientId, PAGE_SIZE, offset);
		} catch (SQLException ex) {
			throw new DatabaseException("Failed to retrieve order previews", ex);
		}

		return new PageResult<>(orders, safePage, totalPages, totalElements, PAGE_SIZE);
	}

	public Map<MyServicePreviewDto, List<ServiceOrderPreviewDto>> getServicesWithCustomersByFreelancerId(Long freelancerId) {
		try {
			return offerOrderDao.findAndMakeServicesWithCustomersByFreelancerId(freelancerId);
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
			offerOrderDao.changeStatus(orderId, SubmissionStatus.ACCEPTED);
		} catch (SQLException ex) {
			throw new DatabaseException("Failed to update order", ex);
		}

		contractService.createContractFromFreelancer(order, order.getEstimatedHours());
	}

	@Transactional(rollbackFor = Exception.class)
	public void rejectOrder(Long orderId, Long freelancerId) {
		getValidatedPendingOrder(orderId, freelancerId);

		try {
			offerOrderDao.changeStatus(orderId, SubmissionStatus.REJECTED);
		} catch (SQLException ex) {
			throw new DatabaseException("Failed to update order", ex);
		}
	}

	private OfferOrder create(OfferOrder order) {
		try {
			OfferOrder createdOrder = offerOrderDao.save(order);

			if (createdOrder == null || createdOrder.getId() == null) {
				throw new OfferOrderCreationException("Creating offer order failed");
			}

			return createdOrder;
		} catch (SQLException ex) {
			throw new DatabaseException("Failed to save offer order", ex);
		}
	}

	@Transactional(rollbackFor = Exception.class)
	public void createOrder(Long offerId, Long clientId, Integer estimatedHours) {
		FreelanceOffer offer = freelanceOfferService.getFreelanceOffer(offerId);

		BigDecimal totalPrice = offer.getHourlyRate().multiply(BigDecimal.valueOf(estimatedHours));
		Wallet wallet = walletService.getWalletOrThrow(clientId);

		if (wallet.getBalance().compareTo(totalPrice) < 0) {
			throw new UserHaveNotEnoughMoneyException("You do not have enough money");
		}

		OfferOrder order = OfferOrder.builder()
				.offerId(offerId)
				.clientId(clientId)
				.estimatedHours(estimatedHours)
				.status(SubmissionStatus.PENDING)
				.build();

		create(order);
	}

	@Transactional(rollbackFor = Exception.class)
	public OfferOrder updateOfferOrder(Long id, OfferOrderUpdateDto dto) {
		OfferOrder offerOrder = getOrder(id);
		offerOrder.setEstimatedHours(dto.estimatedHours());
		offerOrder.setStatus(dto.status());

		try {
			return offerOrderDao.update(offerOrder);
		} catch (SQLException ex) {
			throw new DatabaseException("Failed to update offer order", ex);
		}
	}

	public void deleteOfferOrder(Long id) {
		try {
			offerOrderDao.delete(id);
		} catch (SQLException ex) {
			throw new DatabaseException("Failed to delete offer order", ex);
		}
	}

}

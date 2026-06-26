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
import com.golancer.exception.wallet.InsufficientBalanceException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;

/**
 * Service class responsible for managing user directly placed service orders based on freelance offers.
 * Governs wallet balance estimations, state machine changes (confirm/reject), multi-service mappings,
 * and downstream contract generation triggers.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OfferOrderService {

	private final OfferOrderDao offerOrderDao;

	private final ContractService contractService;
	private final FreelanceOfferService freelanceOfferService;
	private final WalletService walletService;

	private static final Integer PAGE_SIZE = 5;

	/**
	 * Retrieves an offer order instance by its unique identifier.
	 *
	 * @param id the unique ID of the offer order
	 * @return the matched {@link OfferOrder} entity
	 * @throws DatabaseException if a data extraction query fails in the repository layer
	 */
	public OfferOrder getOrder(Long id) {
		try {
			return offerOrderDao.findById(id);
		} catch (SQLException ex) {
			log.error("Database error while retrieving offer order by Id: {}", id, ex);
			throw new DatabaseException("Failed to retrieve offer order", ex);
		}
	}

	/**
	 * Locates a particular intersection mapping between a public freelance offer and a purchasing client.
	 *
	 * @param offerId  the targeted service offer ID
	 * @param clientId the purchasing client ID
	 * @return the matched {@link OfferOrder} entity
	 * @throws DatabaseException if data searching query execution drops
	 */
	public OfferOrder getOrder(Long offerId, Long clientId) {
		try {
			return offerOrderDao.findByOfferIdAndClientId(offerId, clientId);
		} catch (SQLException ex) {
			log.error("Database error while fetching offer order for offer Id: {} and client Id: {}", offerId, clientId, ex);
			throw new DatabaseException("Failed to retrieve offer order", ex);
		}
	}

	/**
	 * Obtains an un-paged array record listing absolutely all orders present within system schemas.
	 *
	 * @return a {@link List} of all historical or active {@link OfferOrder} profiles
	 * @throws DatabaseException if statement processing fails inside global scopes
	 */
	public List<OfferOrder> getOrders() {
		try {
			return offerOrderDao.findAll();
		} catch (SQLException ex) {
			log.error("Database error while fetching all direct offer orders records", ex);
			throw new DatabaseException("Failed to retrieve offer orders", ex);
		}
	}

	/**
	 * Renders a paged slice segment tracking summary data transfers relating to purchasing actions of a client.
	 *
	 * @param clientId  unique target client identity token
	 * @param pageIndex pointer of the chunk collection array row index
	 * @return meta integrated {@link PageResult} tracking relevant {@link OrderPreviewDto} structures
	 * @throws DatabaseException if metadata extraction or pagination statements fail
	 */
	public PageResult<OrderPreviewDto> getOrderPreviewsByClientId(Long clientId, Integer pageIndex) {
		try {
			long totalElements = offerOrderDao.countByClientId(clientId);

			PageResult.PageMeta meta = PageResult.calculate(totalElements, pageIndex, PAGE_SIZE);

			List<OrderPreviewDto> content = offerOrderDao.findAllOrderPreviewsByClientIdPaged(clientId, PAGE_SIZE, meta.offset());

			return new PageResult<>(content, meta.safePage(), meta.totalPages(), totalElements, PAGE_SIZE);
		} catch (SQLException ex) {
			log.error("Database error while compiling paged order previews for client Id: {}", clientId, ex);
			throw new DatabaseException("Failed to retrieve order previews", ex);
		}
	}

	/**
	 * Groups active freelance services and links them to nested arrays tracking distinct client acquisitions.
	 *
	 * @param freelancerId identity string signature of the offer creator
	 * @return grouped {@link Map} tracking summaries aligned to operational buyer items
	 * @throws DatabaseException if complex cross-table mapping collections fail
	 */
	public Map<OfferSummaryDto, List<OrderCustomerPreviewDto>> getServicesWithCustomersByFreelancerId(Long freelancerId) {
		try {
			return offerOrderDao.findOffersWithOrdersByFreelancerId(freelancerId);
		} catch (SQLException ex) {
			log.error("Database error while collecting service-customer direct mapping for freelancer Id: {}", freelancerId, ex);
			throw new DatabaseException("Failed to retrieve services with their customers", ex);
		}
	}

	private OfferOrder getValidatedPendingOrder(Long orderId, Long freelancerId) {
		OfferOrder order = getOrder(orderId);

		if (order.getStatus() != SubmissionStatus.PENDING) {
			log.warn("Order validation failed: Order Id {} status is already {}", orderId, order.getStatus());
			throw new IllegalStateException("Order is not pending");
		}

		FreelanceOffer offer = freelanceOfferService.getFreelanceOffer(order.getOfferId());

		if (!offer.getFreelancerId().equals(freelancerId)) {
			log.warn("Security violation: Freelancer Id {} attempted to act on Order Id {} owned by Freelancer Id {}",
					freelancerId, orderId, offer.getFreelancerId());
			throw new AccessDeniedException("You are not allowed to act on this order");
		}

		return order;
	}

	/**
	 * Confirms an incoming pending client order and initiates contract generation routines.
	 *
	 * @param orderId      unique tracking reference index of the target order
	 * @param freelancerId unique authentication identifier of the accepting actor
	 * @throws IllegalStateException if target statement isn't currently PENDING
	 * @throws AccessDeniedException if accepting individual isn't the mapped offer owner
	 * @throws DatabaseException     if transactional context table updates fail
	 */
	@Transactional(rollbackFor = Exception.class)
	public void confirmOrder(Long orderId, Long freelancerId) {
		OfferOrder order = getValidatedPendingOrder(orderId, freelancerId);

		try {
			offerOrderDao.updateStatus(orderId, SubmissionStatus.ACCEPTED);
			log.info("Order Id {} has been successfully ACCEPTED by freelancer Id {}", orderId, freelancerId);
		} catch (SQLException ex) {
			log.error("Database error while shifting order status to ACCEPTED for order Id: {}", orderId, ex);
			throw new DatabaseException("Failed to update order", ex);
		}

		contractService.createContractFromFreelancer(order, order.getEstimatedHours());
		log.info(" Downstream Contract successfully created from accepted Order Id {}", orderId);
	}

	/**
	 * Declines a pending offer order requested by an active customer.
	 *
	 * @param orderId      unique reference identifier index of the target order
	 * @param freelancerId unique identification key tracker of the declining actor
	 * @throws IllegalStateException if state conditions aren't perfectly matching PENDING marks
	 * @throws AccessDeniedException if declining entity does not own core mapping privileges
	 * @throws DatabaseException     if updating states drops out of transaction limits
	 */
	@Transactional(rollbackFor = Exception.class)
	public void rejectOrder(Long orderId, Long freelancerId) {
		getValidatedPendingOrder(orderId, freelancerId);

		try {
			offerOrderDao.updateStatus(orderId, SubmissionStatus.REJECTED);
			log.info("Order Id {} has been successfully REJECTED by freelancer Id {}", orderId, freelancerId);
		} catch (SQLException ex) {
			log.error("Database error while shifting order status to REJECTED for order Id: {}", orderId, ex);
			throw new DatabaseException("Failed to update order", ex);
		}
	}

	/**
	 * Places a direct contract request on a freelance offer profile and estimates budget requirements.
	 *
	 * @param offerId        target service offer identifier
	 * @param clientId       purchasing user entity reference tracking key
	 * @param estimatedHours volume measurement scale configurations input tracking time bounds
	 * @throws InsufficientBalanceException if total financial costs cross current wallet holdings
	 * @throws DatabaseException            if execution routines fail inside persistent bounds
	 */
	@Transactional(rollbackFor = Exception.class)
	public void createOrder(Long offerId, Long clientId, Integer estimatedHours) {
		FreelanceOffer offer = freelanceOfferService.getFreelanceOffer(offerId);

		BigDecimal totalPrice = offer.getHourlyRate().multiply(BigDecimal.valueOf(estimatedHours));
		Wallet wallet = walletService.getWalletOrThrow(clientId);

		if (wallet.getBalance().compareTo(totalPrice) < 0) {
			log.warn("Direct order entry rejected: Client Id {} has insufficient balance ({} required, {} available)",
					clientId, totalPrice, wallet.getBalance());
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
			log.info("Client Id {} successfully submitted a direct service order for Offer Id {} (Estimated hours: {}, Total potential expense: {})",
					clientId, offerId, estimatedHours, totalPrice);
		} catch (SQLException ex) {
			log.error("Database error while saving new direct service order configuration for client Id: {}", clientId, ex);
			throw new DatabaseException("Failed to save offer order", ex);
		}
	}

}

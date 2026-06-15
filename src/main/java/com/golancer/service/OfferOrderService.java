package com.golancer.service;

import com.golancer.dao.OfferOrderDao;
import com.golancer.data.model.OfferOrder;
import com.golancer.dto.offerOrder.OfferOrderCreateDto;
import com.golancer.dto.offerOrder.OfferOrderUpdateDto;
import com.golancer.exception.DatabaseException;
import com.golancer.exception.offerOrder.OfferOrderCreationException;
import com.golancer.exception.offerOrder.OfferOrderNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.SQLException;
import java.util.List;

@Service
@RequiredArgsConstructor
public class OfferOrderService {

	private final OfferOrderDao offerOrderDao;

	public OfferOrder getOfferOrder(Long id) {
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

	public List<OfferOrder> getOfferOrders() {
		try {
			return offerOrderDao.findAll();
		} catch (SQLException ex) {
			throw new DatabaseException("Failed to retrieve offer orders", ex);
		}
	}

	@Transactional(rollbackFor = Exception.class)
	public OfferOrder createOfferOrder(Long offerId, Long clientId, OfferOrderCreateDto dto) {
		OfferOrder offerOrder = OfferOrder.builder()
				.offerId(offerId)
				.clientId(clientId)
				.estimatedHours(dto.estimatedHours())
				.status(dto.status())
				.build();

		try {
			OfferOrder createdOrder = offerOrderDao.save(offerOrder);

			if (createdOrder == null || createdOrder.getId() == null) {
				throw new OfferOrderCreationException("Creating offer order failed");
			}

			return createdOrder;
		} catch (SQLException ex) {
			throw new DatabaseException("Failed to save offer order", ex);
		}
	}

	@Transactional(rollbackFor = Exception.class)
	public OfferOrder updateOfferOrder(Long id, OfferOrderUpdateDto dto) {
		OfferOrder offerOrder = getOfferOrder(id);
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

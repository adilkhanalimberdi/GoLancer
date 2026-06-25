package com.golancer.contract;

import com.golancer.dao.OfferOrderDao;
import com.golancer.data.enums.JobType;
import com.golancer.data.enums.SourceType;
import com.golancer.data.model.FreelanceOffer;
import com.golancer.data.model.OfferOrder;
import com.golancer.dto.contract.ContractSourceInfo;
import com.golancer.exception.DatabaseException;
import com.golancer.service.FreelanceOfferService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.sql.SQLException;

/**
 * Strategy implementation resolving contract source details compiled from a direct freelance purchase order.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OrderContractSourceResolver implements ContractSourceResolver {

	private final OfferOrderDao offerOrderDao;
	private final FreelanceOfferService freelanceOfferService;

	@Override
	public SourceType getSourceType() {
		return SourceType.ORDER;
	}

	@Override
	public ContractSourceInfo resolve(Long sourceId) {
		OfferOrder order;
		try {
			order = offerOrderDao.findById(sourceId);
		} catch (SQLException ex) {
			log.error("Database tracking error while attempting strategy contract lookups for Order Id: {}", sourceId, ex);
			throw new DatabaseException("Failed to retrieve order for contract resolution", ex);
		}

		FreelanceOffer offer = freelanceOfferService.getFreelanceOffer(order.getOfferId());

		return new ContractSourceInfo(
				offer.getTitle(),
				JobType.HOURLY_RATE,
				offer.getHourlyRate()
		);
	}
}

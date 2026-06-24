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
import org.springframework.stereotype.Component;

import java.sql.SQLException;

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

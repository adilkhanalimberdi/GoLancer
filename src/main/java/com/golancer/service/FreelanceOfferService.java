package com.golancer.service;

import com.golancer.dao.FreelanceOfferDao;
import com.golancer.data.model.FreelanceOffer;
import com.golancer.dto.freelanceOffer.FreelanceOfferCreateDto;
import com.golancer.dto.freelanceOffer.FreelanceOfferUpdateDto;
import com.golancer.dto.freelanceOffer.OfferPreviewDto;
import com.golancer.exception.DatabaseException;
import com.golancer.exception.freelanceOffer.FreelanceOfferCreationException;
import com.golancer.exception.freelanceOffer.FreelanceOfferNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.SQLException;
import java.util.List;

@Service
@RequiredArgsConstructor
public class FreelanceOfferService {

	private final FreelanceOfferDao freelanceOfferDao;

	public FreelanceOffer getFreelanceOffer(Long id) {
		try {
			FreelanceOffer freelanceOffer = freelanceOfferDao.findById(id);

			if (freelanceOffer == null || freelanceOffer.getId() == null) {
				throw new FreelanceOfferNotFoundException("Freelance offer with id " + id + " not found");
			}

			return freelanceOffer;
		} catch (SQLException ex) {
			throw new DatabaseException("Failed to retrieve freelance offer", ex);
		}
	}

	public List<FreelanceOffer> getAllFreelanceOffers() {
		try {
			return freelanceOfferDao.findAll();
		} catch (SQLException ex) {
			throw new DatabaseException("Failed to retrieve freelance offer", ex);
		}
	}

	public List<OfferPreviewDto> getFilteredFreelanceOffers(String search, String sort, String lang) {
		try {
			return freelanceOfferDao.findByLangSearchSort(lang, search, sort);
		} catch (SQLException ex) {
			throw new DatabaseException("Failed to retrieve freelance offers", ex);
		}
	}

	@Transactional(rollbackFor = Exception.class)
	public FreelanceOffer createFreelanceOffer(Long freelancerId, FreelanceOfferCreateDto dto) {
		FreelanceOffer freelanceOffer = FreelanceOffer.builder()
				.title(dto.title())
				.description(dto.description())
				.freelancerId(freelancerId)
				.hourlyRate(dto.hourlyRate())
				.status(dto.status())
				.language(dto.language())
				.build();

		try {
			FreelanceOffer createdOffer = freelanceOfferDao.save(freelanceOffer);

			if (createdOffer == null || createdOffer.getId() == null) {
				throw new FreelanceOfferCreationException("Create freelance offer failed");
			}

			return freelanceOffer;
		} catch (SQLException ex) {
			throw new DatabaseException("Failed to save freelance offer", ex);
		}
	}

	@Transactional(rollbackFor = Exception.class)
	public FreelanceOffer updateFreelanceOffer(Long id, FreelanceOfferUpdateDto dto) {
		FreelanceOffer freelanceOffer = getFreelanceOffer(id);
		freelanceOffer.setTitle(dto.title());
		freelanceOffer.setDescription(dto.description());
		freelanceOffer.setHourlyRate(dto.hourlyRate());
		freelanceOffer.setStatus(dto.status());
		freelanceOffer.setLanguage(dto.language());

		try {
			return freelanceOfferDao.update(freelanceOffer);
		} catch (SQLException ex) {
			throw new DatabaseException("Failed to update freelance offer", ex);
		}
	}

	public void deleteFreelanceOffer(Long id) {
		try {
			freelanceOfferDao.delete(id);
		} catch (SQLException ex) {
			throw new DatabaseException("Failed to delete freelance offer", ex);
		}
	}

}

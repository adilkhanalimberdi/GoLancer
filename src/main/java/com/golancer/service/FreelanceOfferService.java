package com.golancer.service;

import com.golancer.dao.FreelanceOfferDao;
import com.golancer.data.enums.OfferStatus;
import com.golancer.data.model.FreelanceOffer;
import com.golancer.data.model.PageResult;
import com.golancer.dto.freelanceOffer.OfferCreateDto;
import com.golancer.dto.freelanceOffer.OfferPreviewDto;
import com.golancer.exception.DatabaseException;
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

	private static final int PAGE_SIZE = 5;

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

	public PageResult<OfferPreviewDto> getFilteredOfferPreviewsPaged(String search, String sort, String lang, int pageIndex) {
		try {
			long totalElements = freelanceOfferDao.countByFilters(lang, search);

			PageResult.PageMeta meta = PageResult.calculate(totalElements, pageIndex, PAGE_SIZE);

			List<OfferPreviewDto> content = freelanceOfferDao.findPagedByFilters(lang, search, sort, PAGE_SIZE, meta.offset());
			return new PageResult<>(content, meta.safePage(), meta.totalPages(), totalElements, PAGE_SIZE);
		} catch (SQLException ex) {
			throw new DatabaseException("Failed to retrieve freelance offers", ex);
		}
	}

	@Transactional(rollbackFor = Exception.class)
	public void createFreelanceOffer(Long freelancerId, OfferCreateDto dto) {
		FreelanceOffer freelanceOffer = FreelanceOffer.builder()
				.title(dto.title())
				.description(dto.description())
				.freelancerId(freelancerId)
				.hourlyRate(dto.hourlyRate())
				.status(OfferStatus.ACTIVE)
				.language(dto.language())
				.build();

		try {
			freelanceOfferDao.save(freelanceOffer);
		} catch (SQLException ex) {
			throw new DatabaseException("Failed to save freelance offer", ex);
		}
	}

}

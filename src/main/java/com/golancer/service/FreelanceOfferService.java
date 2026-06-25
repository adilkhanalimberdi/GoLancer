package com.golancer.service;

import com.golancer.dao.FreelanceOfferDao;
import com.golancer.data.enums.OfferStatus;
import com.golancer.data.model.FreelanceOffer;
import com.golancer.data.model.PageResult;
import com.golancer.dto.freelanceOffer.OfferCreateDto;
import com.golancer.dto.freelanceOffer.OfferPreviewDto;
import com.golancer.exception.DatabaseException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.SQLException;
import java.util.List;

/**
 * Service class managing freelance service offers. Handles catalog operations,
 * creation of new public offers, and advanced filtered searching with page calculation.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class FreelanceOfferService {

	private final FreelanceOfferDao freelanceOfferDao;

	private static final int PAGE_SIZE = 5;

	/**
	 * Retrieves a freelance offer by its unique identifier.
	 *
	 * @param id the unique ID of the freelance offer
	 * @return the found {@link FreelanceOffer} entity
	 * @throws DatabaseException if a database access error occurs during retrieval
	 */
	public FreelanceOffer getFreelanceOffer(Long id) {
		try {
			return freelanceOfferDao.findById(id);
		} catch (SQLException ex) {
			log.error("Database error while retrieving freelance offer by Id: {}", id, ex);
			throw new DatabaseException("Failed to retrieve freelance offer", ex);
		}
	}

	/**
	 * Fetches a paginated summary list of active freelance offers matching search criteria.
	 *
	 * @param search    query keyword matching title or description strings
	 * @param sort      sorting target field statement (e.g., price, date)
	 * @param lang      target language specification filter
	 * @param pageIndex the requested page offset pointer
	 * @return a {@link PageResult} containing specific metadata frames and matched {@link OfferPreviewDto} elements
	 * @throws DatabaseException if SQL selection statements fail to compile or execute
	 */
	public PageResult<OfferPreviewDto> getFilteredOfferPreviewsPaged(String search, String sort, String lang, int pageIndex) {
		log.debug("Fetching freelance offers catalog with arguments - search: '{}', sort: '{}', language: '{}', page: {}",
				search, sort, lang, pageIndex);
		try {
			long totalElements = freelanceOfferDao.countByFilters(lang, search);

			PageResult.PageMeta meta = PageResult.calculate(totalElements, pageIndex, PAGE_SIZE);

			List<OfferPreviewDto> content = freelanceOfferDao.findPagedByFilters(lang, search, sort, PAGE_SIZE, meta.offset());
			return new PageResult<>(content, meta.safePage(), meta.totalPages(), totalElements, PAGE_SIZE);
		} catch (SQLException ex) {
			log.error("Database error while aggregating freelance offers search catalog results", ex);
			throw new DatabaseException("Failed to retrieve freelance offers", ex);
		}
	}

	/**
	 * Registers and publishes a new market service offer proposed by a freelancer.
	 *
	 * @param freelancerId the identifier of the freelancer profile
	 * @param dto          the structural data configurations payload mapping
	 * @throws DatabaseException if data persistence statements abort within transactional boundaries
	 */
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
			log.info("Freelancer Id {} successfully published a new gig offer titled: '{}'", freelancerId, dto.title());
		} catch (SQLException ex) {
			log.error("Database error during inserting new freelance offer layout for freelancer Id: {}", freelancerId, ex);
			throw new DatabaseException("Failed to save freelance offer", ex);
		}
	}

}

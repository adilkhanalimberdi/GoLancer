package com.golancer.service;

import com.golancer.dao.FreelanceOfferDao;
import com.golancer.data.enums.Language;
import com.golancer.data.enums.OfferStatus;
import com.golancer.data.model.FreelanceOffer;
import com.golancer.data.model.PageResult;
import com.golancer.dto.freelanceOffer.OfferCreateDto;
import com.golancer.dto.freelanceOffer.OfferPreviewDto;
import com.golancer.exception.DatabaseException;
import com.golancer.exception.freelanceOffer.FreelanceOfferNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FreelanceOfferServiceTest {

	@Mock
	private FreelanceOfferDao freelanceOfferDao;

	@InjectMocks
	private FreelanceOfferService freelanceOfferService;

	private FreelanceOffer testOffer;

	@BeforeEach
	void setUp() {
		testOffer = FreelanceOffer.builder()
				.id(1L)
				.title("Java Developer")
				.description("Spring Boot development")
				.freelancerId(10L)
				.hourlyRate(BigDecimal.valueOf(50))
				.status(OfferStatus.ACTIVE)
				.language(Language.EN)
				.build();
	}

	// ─── getFreelanceOffer ────────────────────────────────────────────

	@Test
	void getFreelanceOffer_whenOfferExists_returnsOffer() throws SQLException {
		when(freelanceOfferDao.findById(1L)).thenReturn(testOffer);

		FreelanceOffer result = freelanceOfferService.getFreelanceOffer(1L);

		assertThat(result.getId()).isEqualTo(1L);
		assertThat(result.getTitle()).isEqualTo("Java Developer");
		assertThat(result.getHourlyRate()).isEqualByComparingTo(BigDecimal.valueOf(50));
	}

	@Test
	void getFreelanceOffer_whenOfferNotFound_throwsFreelanceOfferNotFoundException() throws SQLException {
		when(freelanceOfferDao.findById(1L))
				.thenThrow(new FreelanceOfferNotFoundException("not found"));

		assertThatThrownBy(() -> freelanceOfferService.getFreelanceOffer(1L))
				.isInstanceOf(FreelanceOfferNotFoundException.class);
	}

	@Test
	void getFreelanceOffer_whenDaoThrows_throwsDatabaseException() throws SQLException {
		when(freelanceOfferDao.findById(1L)).thenThrow(new SQLException("db error"));

		assertThatThrownBy(() -> freelanceOfferService.getFreelanceOffer(1L))
				.isInstanceOf(DatabaseException.class);
	}

	// ─── getFilteredOfferPreviewsPaged ────────────────────────────────

	@Test
	void getFilteredOfferPreviewsPaged_whenOffersExist_returnsPageResult() throws SQLException {
		List<OfferPreviewDto> offers = List.of(
				new OfferPreviewDto(1L, "Java Developer", "desc",
						BigDecimal.valueOf(50), OfferStatus.ACTIVE,
						null, Language.EN, 10L, "John")
		);

		when(freelanceOfferDao.countByFilters("EN", "java")).thenReturn(1L);
		when(freelanceOfferDao.findPagedByFilters("EN", "java", "newest", 5, 0L))
				.thenReturn(offers);

		PageResult<OfferPreviewDto> result =
				freelanceOfferService.getFilteredOfferPreviewsPaged("java", "newest", "EN", 0);

		assertThat(result.getContent()).hasSize(1);
		assertThat(result.getTotalElements()).isEqualTo(1L);
		assertThat(result.getCurrentPage()).isEqualTo(0);
		assertThat(result.getTotalPages()).isEqualTo(1);
	}

	@Test
	void getFilteredOfferPreviewsPaged_whenNoOffers_returnsEmptyPage() throws SQLException {
		when(freelanceOfferDao.countByFilters(any(), any())).thenReturn(0L);
		when(freelanceOfferDao.findPagedByFilters(any(), any(), any(), anyInt(), anyLong()))
				.thenReturn(List.of());

		PageResult<OfferPreviewDto> result =
				freelanceOfferService.getFilteredOfferPreviewsPaged("", "newest", "EN", 0);

		assertThat(result.getContent()).isEmpty();
		assertThat(result.getTotalElements()).isEqualTo(0L);
		assertThat(result.getTotalPages()).isEqualTo(0);
	}

	@Test
	void getFilteredOfferPreviewsPaged_whenPageIndexExceedsTotal_returnsLastPage() throws SQLException {
		List<OfferPreviewDto> offers = List.of(
				new OfferPreviewDto(1L, "Java Developer", "desc",
						BigDecimal.valueOf(50), OfferStatus.ACTIVE,
						null, Language.EN, 10L, "John")
		);

		when(freelanceOfferDao.countByFilters("EN", "")).thenReturn(5L);
		when(freelanceOfferDao.findPagedByFilters(eq("EN"), eq(""), eq("newest"), eq(5), anyLong()))
				.thenReturn(offers);

		PageResult<OfferPreviewDto> result =
				freelanceOfferService.getFilteredOfferPreviewsPaged("", "newest", "EN", 99);

		assertThat(result.getCurrentPage()).isEqualTo(0);
	}

	@Test
	void getFilteredOfferPreviewsPaged_whenDaoThrows_throwsDatabaseException() throws SQLException {
		when(freelanceOfferDao.countByFilters(any(), any())).thenThrow(new SQLException());

		assertThatThrownBy(() ->
				freelanceOfferService.getFilteredOfferPreviewsPaged("", "newest", "EN", 0))
				.isInstanceOf(DatabaseException.class);
	}

	// ─── createFreelanceOffer ─────────────────────────────────────────

	@Test
	void createFreelanceOffer_whenValid_savesOfferWithCorrectFields() throws SQLException {
		OfferCreateDto dto = new OfferCreateDto(
				"Java Developer", "Spring Boot development",
				BigDecimal.valueOf(50), Language.EN
		);

		freelanceOfferService.createFreelanceOffer(10L, dto);

		verify(freelanceOfferDao).save(argThat(offer ->
				offer.getTitle().equals("Java Developer") &&
						offer.getFreelancerId().equals(10L) &&
						offer.getStatus() == OfferStatus.ACTIVE &&
						offer.getHourlyRate().compareTo(BigDecimal.valueOf(50)) == 0 &&
						offer.getLanguage() == Language.EN
		));
	}

	@Test
	void createFreelanceOffer_whenDaoThrows_throwsDatabaseException() throws SQLException {
		OfferCreateDto dto = new OfferCreateDto(
				"Java Developer", "desc",
				BigDecimal.valueOf(50), Language.EN
		);

		when(freelanceOfferDao.save(any())).thenThrow(new SQLException());

		assertThatThrownBy(() -> freelanceOfferService.createFreelanceOffer(10L, dto))
				.isInstanceOf(DatabaseException.class);
	}

}

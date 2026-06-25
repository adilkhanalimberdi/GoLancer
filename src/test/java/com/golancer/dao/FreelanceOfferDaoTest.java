package com.golancer.dao;

import com.golancer.data.enums.Language;
import com.golancer.data.enums.OfferStatus;
import com.golancer.data.enums.UserRole;
import com.golancer.data.model.FreelanceOffer;
import com.golancer.data.model.User;
import com.golancer.dto.freelanceOffer.OfferPreviewDto;
import com.golancer.exception.freelanceOffer.FreelanceOfferNotFoundException;
import com.golancer.exception.freelanceOffer.FreelanceOfferUpdateException;
import com.golancer.mapper.FreelanceOfferMapper;
import com.golancer.mapper.UserMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("FreelanceOfferDao Tests")
public class FreelanceOfferDaoTest extends BaseDaoTest {

	private FreelanceOfferDao freelanceOfferDao;
	private UserDao userDao;
	private User freelancer;

	@BeforeEach
	void setUp() throws SQLException {
		freelanceOfferDao = new FreelanceOfferDao(dataSource, new FreelanceOfferMapper());
		userDao = new UserDao(dataSource, new UserMapper());

		freelancer = userDao.save(User.builder()
				.name("Adilkhan Dev")
				.email("adilkhan@gmail.com")
				.password("securepass")
				.role(UserRole.FREELANCER)
				.preferredLanguage(Language.EN)
				.isActive(true)
				.build());
	}

	private FreelanceOffer buildOffer(String title, Long freelancerId) {
		return FreelanceOffer.builder()
				.title(title)
				.description("Expert Java & QA Automation services")
				.freelancerId(freelancerId)
				.hourlyRate(BigDecimal.valueOf(45.00))
				.status(OfferStatus.ACTIVE)
				.language(Language.EN)
				.build();
	}

	@Test
	void save_whenValid_assignsIdAndPersistsAllFields() throws SQLException {
		FreelanceOffer offer = buildOffer("Backend Development", freelancer.getId());

		FreelanceOffer saved = freelanceOfferDao.save(offer);

		assertThat(saved.getId()).isNotNull().isPositive();

		FreelanceOffer found = freelanceOfferDao.findById(saved.getId());
		assertThat(found.getTitle()).isEqualTo(offer.getTitle());
		assertThat(found.getDescription()).isEqualTo(offer.getDescription());
		assertThat(found.getFreelancerId()).isEqualTo(offer.getFreelancerId());
		assertThat(found.getHourlyRate()).isEqualByComparingTo(offer.getHourlyRate());
		assertThat(found.getStatus()).isEqualTo(offer.getStatus());
		assertThat(found.getLanguage()).isEqualTo(offer.getLanguage());
	}

	@Test
	void findById_whenNotExists_throwsFreelanceOfferNotFoundException() {
		assertThatThrownBy(() -> freelanceOfferDao.findById(99999L))
				.isInstanceOf(FreelanceOfferNotFoundException.class);
	}

	@Test
	void update_whenValid_updatesFieldsAsExpected() throws SQLException {
		FreelanceOffer saved = freelanceOfferDao.save(buildOffer("QA Automation", freelancer.getId()));
		saved.setTitle("Advanced QA Automation");
		saved.setHourlyRate(BigDecimal.valueOf(60.00));
		saved.setStatus(OfferStatus.PAUSED);

		FreelanceOffer updated = freelanceOfferDao.update(saved);

		FreelanceOffer found = freelanceOfferDao.findById(updated.getId());
		assertThat(found.getTitle()).isEqualTo("Advanced QA Automation");
		assertThat(found.getHourlyRate()).isEqualByComparingTo(BigDecimal.valueOf(60.00));
		assertThat(found.getStatus()).isEqualTo(OfferStatus.PAUSED);
	}

	@Test
	void update_whenOfferNotExists_throwsFreelanceOfferUpdateException() {
		FreelanceOffer ghostOffer = buildOffer("Ghost Offer", freelancer.getId());
		ghostOffer.setId(99999L);

		assertThatThrownBy(() -> freelanceOfferDao.update(ghostOffer))
				.isInstanceOf(FreelanceOfferUpdateException.class);
	}

	@Test
	void delete_whenExists_removesFromDatabase() throws SQLException {
		FreelanceOffer saved = freelanceOfferDao.save(buildOffer("To Be Deleted", freelancer.getId()));

		freelanceOfferDao.delete(saved.getId());

		assertThatThrownBy(() -> freelanceOfferDao.findById(saved.getId()))
				.isInstanceOf(FreelanceOfferNotFoundException.class);
	}

	@Test
	void delete_whenNotExists_throwsFreelanceOfferNotFoundException() {
		assertThatThrownBy(() -> freelanceOfferDao.delete(99999L))
				.isInstanceOf(FreelanceOfferNotFoundException.class);
	}

	@Test
	void countByFilters_returnsCorrectCount() throws SQLException {
		freelanceOfferDao.save(buildOffer("Spring Boot Developer", freelancer.getId()));

		Long countWithMatch = freelanceOfferDao.countByFilters("en", "Spring");
		assertThat(countWithMatch).isEqualTo(1L);

		Long countWithoutMatch = freelanceOfferDao.countByFilters("en", "Python");
		assertThat(countWithoutMatch).isEqualTo(0L);
	}

	@Test
	void findPagedByFilters_withNewestSort_returnsCorrectDto() throws SQLException {
		FreelanceOffer saved = freelanceOfferDao.save(buildOffer("Spring Boot Expert", freelancer.getId()));

		List<OfferPreviewDto> result = freelanceOfferDao.findPagedByFilters(
				"en", "Expert", "newest", 10, 0L
		);

		assertThat(result).hasSize(1);
		OfferPreviewDto dto = result.getFirst();
		assertThat(dto.id()).isEqualTo(saved.getId());
		assertThat(dto.title()).isEqualTo(saved.getTitle());
		assertThat(dto.freelancerId()).isEqualTo(freelancer.getId());
		assertThat(dto.freelancerName()).isEqualTo(freelancer.getName());
	}

	@Test
	void findPagedByFilters_withOldestSort_returnsCorrectDto() throws SQLException {
		FreelanceOffer saved = freelanceOfferDao.save(buildOffer("Spring Boot Expert", freelancer.getId()));

		List<OfferPreviewDto> result = freelanceOfferDao.findPagedByFilters(
				"en", "Expert", "oldest", 10, 0L
		);

		assertThat(result).hasSize(1);
		assertThat(result.getFirst().id()).isEqualTo(saved.getId());
	}
}
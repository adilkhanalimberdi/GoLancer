package com.golancer.dao;

import com.golancer.data.enums.*;
import com.golancer.data.model.FreelanceOffer;
import com.golancer.data.model.OfferOrder;
import com.golancer.data.model.User;
import com.golancer.dto.freelanceOffer.OfferSummaryDto;
import com.golancer.dto.offerOrder.OrderCustomerPreviewDto;
import com.golancer.dto.offerOrder.OrderPreviewDto;
import com.golancer.exception.offerOrder.OfferOrderNotFoundException;
import com.golancer.exception.offerOrder.OfferOrderUpdateException;
import com.golancer.mapper.FreelanceOfferMapper;
import com.golancer.mapper.OfferOrderMapper;
import com.golancer.mapper.UserMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("OfferOrderDao Tests")
public class OfferOrderDaoTest extends BaseDaoTest {

	private OfferOrderDao offerOrderDao;
	private UserDao userDao;
	private FreelanceOfferDao freelanceOfferDao;

	private User client;
	private User freelancer;
	private FreelanceOffer offer;

	@BeforeEach
	void setUp() throws SQLException {
		offerOrderDao = new OfferOrderDao(dataSource, new OfferOrderMapper());
		userDao = new UserDao(dataSource, new UserMapper());
		freelanceOfferDao = new FreelanceOfferDao(dataSource, new FreelanceOfferMapper());

		client = userDao.save(User.builder()
				.name("Zhaslan Client")
				.email("zhas@gmail.com")
				.password("pass")
				.role(UserRole.CLIENT)
				.preferredLanguage(Language.EN)
				.isActive(true)
				.build());

		freelancer = userDao.save(User.builder()
				.name("Adilkhan Freelancer")
				.email("adil@gmail.com")
				.password("pass")
				.role(UserRole.FREELANCER)
				.preferredLanguage(Language.EN)
				.isActive(true)
				.build());

		offer = freelanceOfferDao.save(FreelanceOffer.builder()
				.title("Java Spring Boot Development")
				.description("Building clean REST APIs")
				.freelancerId(freelancer.getId())
				.hourlyRate(BigDecimal.valueOf(50))
				.status(OfferStatus.ACTIVE)
				.language(Language.EN)
				.build());
	}

	private OfferOrder buildOrder(Long offerId, Long clientId) {
		return OfferOrder.builder()
				.offerId(offerId)
				.clientId(clientId)
				.estimatedHours(10)
				.status(SubmissionStatus.PENDING)
				.build();
	}

	@Test
	void save_whenValid_assignsIdAndPersistsFields() throws SQLException {
		OfferOrder order = buildOrder(offer.getId(), client.getId());

		OfferOrder saved = offerOrderDao.save(order);

		assertThat(saved.getId()).isNotNull().isPositive();

		OfferOrder found = offerOrderDao.findById(saved.getId());
		assertThat(found.getOfferId()).isEqualTo(saved.getOfferId());
		assertThat(found.getClientId()).isEqualTo(client.getId());
		assertThat(found.getEstimatedHours()).isEqualTo(10);
		assertThat(found.getStatus()).isEqualTo(SubmissionStatus.PENDING);
	}

	@Test
	void findById_whenNotExists_throwsOfferOrderNotFoundException() {
		assertThatThrownBy(() -> offerOrderDao.findById(99999L))
				.isInstanceOf(OfferOrderNotFoundException.class);
	}

	@Test
	void findAll_returnsAllOrders() throws SQLException {
		assertThat(offerOrderDao.findAll()).isEmpty();

		offerOrderDao.save(buildOrder(offer.getId(), client.getId()));

		assertThat(offerOrderDao.findAll()).hasSize(1);
	}

	@Test
	void update_whenValid_updatesHoursAndStatus() throws SQLException {
		OfferOrder saved = offerOrderDao.save(buildOrder(offer.getId(), client.getId()));
		saved.setEstimatedHours(25);
		saved.setStatus(SubmissionStatus.ACCEPTED);

		OfferOrder updated = offerOrderDao.update(saved);

		OfferOrder found = offerOrderDao.findById(updated.getId());
		assertThat(found.getEstimatedHours()).isEqualTo(25);
		assertThat(found.getStatus()).isEqualTo(SubmissionStatus.ACCEPTED);
	}

	@Test
	void update_whenNotExists_throwsOfferOrderUpdateException() {
		OfferOrder ghostOrder = buildOrder(offer.getId(), client.getId());
		ghostOrder.setId(99999L);

		assertThatThrownBy(() -> offerOrderDao.update(ghostOrder))
				.isInstanceOf(OfferOrderUpdateException.class);
	}

	@Test
	void updateStatus_whenValid_updatesStatusOnly() throws SQLException {
		OfferOrder saved = offerOrderDao.save(buildOrder(offer.getId(), client.getId()));

		offerOrderDao.updateStatus(saved.getId(), SubmissionStatus.REJECTED);

		OfferOrder found = offerOrderDao.findById(saved.getId());
		assertThat(found.getStatus()).isEqualTo(SubmissionStatus.REJECTED);
	}

	@Test
	void updateStatus_whenNotExists_throwsOfferOrderUpdateException() {
		assertThatThrownBy(() -> offerOrderDao.updateStatus(99999L, SubmissionStatus.ACCEPTED))
				.isInstanceOf(OfferOrderUpdateException.class);
	}

	@Test
	void delete_whenExists_removesRecord() throws SQLException {
		OfferOrder saved = offerOrderDao.save(buildOrder(offer.getId(), client.getId()));

		offerOrderDao.delete(saved.getId());

		assertThatThrownBy(() -> offerOrderDao.findById(saved.getId()))
				.isInstanceOf(OfferOrderNotFoundException.class);
	}

	@Test
	void delete_whenNotExists_throwsOfferOrderNotFoundException() {
		assertThatThrownBy(() -> offerOrderDao.delete(99999L))
				.isInstanceOf(OfferOrderNotFoundException.class);
	}

	@Test
	void countByClientId_returnsCorrectCount() throws SQLException {
		assertThat(offerOrderDao.countByClientId(client.getId())).isEqualTo(0L);

		offerOrderDao.save(buildOrder(offer.getId(), client.getId()));

		assertThat(offerOrderDao.countByClientId(client.getId())).isEqualTo(1L);
	}

	@Test
	void findByOfferIdAndClientId_returnsLatestOrder() throws SQLException {
		OfferOrder saved = offerOrderDao.save(buildOrder(offer.getId(), client.getId()));

		OfferOrder found = offerOrderDao.findByOfferIdAndClientId(offer.getId(), client.getId());
		assertThat(found).isNotNull();
		assertThat(found.getId()).isEqualTo(saved.getId());

		assertThat(offerOrderDao.findByOfferIdAndClientId(9999L, client.getId())).isNull();
	}

	@Test
	void findAllOrderPreviewsByClientIdPaged_calculatesTotalPriceCorrectly() throws SQLException {
		OfferOrder saved = offerOrderDao.save(buildOrder(offer.getId(), client.getId()));

		List<OrderPreviewDto> previews = offerOrderDao.findAllOrderPreviewsByClientIdPaged(client.getId(), 5, 0L);

		assertThat(previews).hasSize(1);
		OrderPreviewDto dto = previews.getFirst();
		assertThat(dto.title()).isEqualTo(offer.getTitle());
		assertThat(dto.freelancerName()).isEqualTo(freelancer.getName());
		assertThat(dto.estimatedHours()).isEqualTo(10);
		assertThat(dto.totalPrice()).isEqualByComparingTo(BigDecimal.valueOf(500));
	}

	@Test
	void findOffersWithOrdersByFreelancerId_coversFullAndEmptyOffers() throws SQLException {
		OfferOrder savedOrder = offerOrderDao.save(buildOrder(offer.getId(), client.getId()));

		FreelanceOffer emptyOffer = freelanceOfferDao.save(FreelanceOffer.builder()
				.title("Empty Python Offer")
				.description("No orders here")
				.freelancerId(freelancer.getId())
				.hourlyRate(BigDecimal.valueOf(30))
				.status(OfferStatus.ACTIVE)
				.language(Language.EN)
				.build());

		Map<OfferSummaryDto, List<OrderCustomerPreviewDto>> result = offerOrderDao.findOffersWithOrdersByFreelancerId(freelancer.getId());

		assertThat(result).hasSize(2);

		OfferSummaryDto fullOfferDto = result.keySet().stream().filter(o -> o.serviceId().equals(offer.getId())).findFirst().orElseThrow();
		OfferSummaryDto emptyOfferDto = result.keySet().stream().filter(o -> o.serviceId().equals(emptyOffer.getId())).findFirst().orElseThrow();

		assertThat(result.get(fullOfferDto)).hasSize(1);
		assertThat(result.get(fullOfferDto).getFirst().orderId()).isEqualTo(savedOrder.getId());
		assertThat(result.get(fullOfferDto).getFirst().customerName()).isEqualTo(client.getName());

		assertThat(result.get(emptyOfferDto)).isEmpty();
	}
}
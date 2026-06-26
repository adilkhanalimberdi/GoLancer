package com.golancer.dao;

import com.golancer.data.enums.*;
import com.golancer.data.model.Contract;
import com.golancer.data.model.User;
import com.golancer.exception.contract.ContractNotFoundException;
import com.golancer.exception.contract.ContractUpdateException;
import com.golancer.mapper.ContractMapper;
import com.golancer.mapper.UserMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("ContractDao Tests")
public class ContractDaoTest extends BaseDaoTest {

	private ContractDao contractDao;
	private UserDao userDao;

	private User client;
	private User freelancer;

	@BeforeEach
	void setUp() throws SQLException {
		contractDao = new ContractDao(dataSource, new ContractMapper());
		userDao = new UserDao(dataSource, new UserMapper());

		client = userDao.save(User.builder()
				.name("Contractor Client")
				.email("contract.client@gmail.com")
				.password("pass")
				.role(UserRole.CLIENT)
				.preferredLanguage(Language.EN)
				.isActive(true)
				.build());

		freelancer = userDao.save(User.builder()
				.name("Contractor Freelancer")
				.email("contract.free@gmail.com")
				.password("pass")
				.role(UserRole.FREELANCER)
				.preferredLanguage(Language.RU)
				.isActive(true)
				.build());
	}

	private Contract buildContract(Long clientId, Long freelancerId) {
		return Contract.builder()
				.sourceType(SourceType.APPLICATION)
				.sourceId(1L)
				.clientId(clientId)
				.freelancerId(freelancerId)
				.agreedPrice(BigDecimal.valueOf(1000.00))
				.status(ContractStatus.IN_PROGRESS)
				.build();
	}

	@Test
	void save_whenValid_assignsIdAndPersistsFields() throws SQLException {
		Contract contract = buildContract(client.getId(), freelancer.getId());

		Contract saved = contractDao.save(contract);

		assertThat(saved.getId()).isNotNull().isPositive();

		Contract found = contractDao.findById(saved.getId());
		assertThat(found.getSourceType()).isEqualTo(contract.getSourceType());
		assertThat(found.getSourceId()).isEqualTo(contract.getSourceId());
		assertThat(found.getClientId()).isEqualTo(contract.getClientId());
		assertThat(found.getFreelancerId()).isEqualTo(contract.getFreelancerId());
		assertThat(found.getAgreedPrice()).isEqualByComparingTo(contract.getAgreedPrice());
		assertThat(found.getStatus()).isEqualTo(contract.getStatus());
	}

	@Test
	void findById_whenNotExists_throwsContractNotFoundException() {
		assertThatThrownBy(() -> contractDao.findById(99999L))
				.isInstanceOf(ContractNotFoundException.class);
	}

	@Test
	void update_whenValid_updatesPriceAndStatus() throws SQLException {
		Contract saved = contractDao.save(buildContract(client.getId(), freelancer.getId()));
		saved.setAgreedPrice(BigDecimal.valueOf(1250.00));
		saved.setStatus(ContractStatus.COMPLETED);

		Contract updated = contractDao.update(saved);

		Contract found = contractDao.findById(updated.getId());
		assertThat(found.getAgreedPrice()).isEqualByComparingTo(BigDecimal.valueOf(1250.00));
		assertThat(found.getStatus()).isEqualTo(ContractStatus.COMPLETED);
	}

	@Test
	void update_whenNotExists_throwsContractUpdateException() {
		Contract ghostContract = buildContract(client.getId(), freelancer.getId());
		ghostContract.setId(99999L);

		assertThatThrownBy(() -> contractDao.update(ghostContract))
				.isInstanceOf(ContractUpdateException.class);
	}

	@Test
	void delete_whenExists_removesRecord() throws SQLException {
		Contract saved = contractDao.save(buildContract(client.getId(), freelancer.getId()));

		contractDao.delete(saved.getId());

		assertThatThrownBy(() -> contractDao.findById(saved.getId()))
				.isInstanceOf(ContractNotFoundException.class);
	}

	@Test
	void delete_whenNotExists_throwsContractNotFoundException() {
		assertThatThrownBy(() -> contractDao.delete(99999L))
				.isInstanceOf(ContractNotFoundException.class);
	}

	@Test
	void findByClientId_withNullStatus_returnsAllClientContracts() throws SQLException {
		contractDao.save(buildContract(client.getId(), freelancer.getId()));

		List<Contract> contracts = contractDao.findByClientId(client.getId(), null);

		assertThat(contracts).hasSize(1);
		assertThat(contracts.getFirst().getClientId()).isEqualTo(client.getId());
	}

	@Test
	void findByClientId_withSpecificStatus_returnsMatchingContracts() throws SQLException {
		Contract contract = buildContract(client.getId(), freelancer.getId());
		contractDao.save(contract);

		List<Contract> activeContracts = contractDao.findByClientId(client.getId(), ContractStatus.IN_PROGRESS);
		List<Contract> completedContracts = contractDao.findByClientId(client.getId(), ContractStatus.COMPLETED);

		assertThat(activeContracts).hasSize(1);
		assertThat(completedContracts).isEmpty();
	}

	@Test
	void findByFreelancerId_withNullStatus_returnsAllFreelancerContracts() throws SQLException {
		contractDao.save(buildContract(client.getId(), freelancer.getId()));

		List<Contract> contracts = contractDao.findByFreelancerId(freelancer.getId(), null);

		assertThat(contracts).hasSize(1);
		assertThat(contracts.getFirst().getFreelancerId()).isEqualTo(freelancer.getId());
	}

	@Test
	void findByFreelancerId_withSpecificStatus_returnsMatchingContracts() throws SQLException {
		contractDao.save(buildContract(client.getId(), freelancer.getId()));

		List<Contract> activeContracts = contractDao.findByFreelancerId(freelancer.getId(), ContractStatus.IN_PROGRESS);
		assertThat(activeContracts).hasSize(1);
	}
}
package com.golancer.service;

import com.golancer.dao.ContractDao;
import com.golancer.data.model.Contract;
import com.golancer.dto.contract.ContractCreateDto;
import com.golancer.dto.contract.ContractUpdateDto;
import com.golancer.exception.DatabaseException;
import com.golancer.exception.contract.ContractCreationException;
import com.golancer.exception.contract.ContractNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.SQLException;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ContractService {

	private final ContractDao contractDao;

	public Contract getContract(Long id) {
		try {
			Contract contract = contractDao.findById(id);

			if (contract == null || contract.getId() == null) {
				throw new ContractNotFoundException("Contract with id " + id + " not found");
			}

			return contract;
		} catch (SQLException ex) {
			throw new DatabaseException("Failed to retrieve contract by id " + id, ex);
		}
	}

	public List<Contract> getContracts() {
		try {
			return contractDao.findAll();
		} catch (SQLException ex) {
			throw new DatabaseException("Failed to retrieve all contracts", ex);
		}
	}

	private Contract createContract(Contract contract) {
		try {
			Contract createdContract = contractDao.save(contract);

			if (createdContract == null || createdContract.getId() == null) {
				throw new ContractCreationException("Creating contract failed, no id obtained");
			}

			return createdContract;
		} catch (SQLException ex) {
			throw new DatabaseException("Failed to create contract", ex);
		}
	}

	@Transactional(rollbackFor = Exception.class)
	public Contract createContractForApplication(Long applicationId, ContractCreateDto dto) {
		Contract contract = Contract.builder()
				.applicationId(applicationId)
				.orderId(null)
				.agreedPrice(dto.agreedPrice())
				.status(dto.status())
				.build();

		return createContract(contract);
	}

	@Transactional(rollbackFor = Exception.class)
	public Contract createContractForOrder(Long orderId, ContractCreateDto dto) {
		Contract contract = Contract.builder()
				.applicationId(null)
				.orderId(orderId)
				.agreedPrice(dto.agreedPrice())
				.status(dto.status())
				.build();

		return createContract(contract);
	}

	@Transactional(rollbackFor = Exception.class)
	public Contract updateContract(Long id, ContractUpdateDto dto) {
		Contract contract = getContract(id);
		contract.setAgreedPrice(dto.agreedPrice());
		contract.setStatus(dto.status());

		try {
			return contractDao.update(contract);
		} catch (SQLException ex) {
			throw new DatabaseException("Failed to update contract by id " + id, ex);
		}
	}

	public void deleteContract(Long id) {
		try {
			contractDao.delete(id);
		} catch (SQLException ex) {
			throw new DatabaseException("Failed to delete contract by id " + id, ex);
		}
	}

}

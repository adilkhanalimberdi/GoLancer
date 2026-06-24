package com.golancer.contract;

import com.golancer.data.enums.SourceType;
import com.golancer.dto.contract.ContractSourceInfo;

public interface ContractSourceResolver {
	SourceType getSourceType();
	ContractSourceInfo resolve(Long sourceId);
}

package com.golancer.contract;

import com.golancer.data.enums.SourceType;

public interface ContractSourceResolver {
	SourceType getSourceType();
	ContractSourceInfo resolve(Long sourceId);
}

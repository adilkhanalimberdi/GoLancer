package com.golancer.contract;

import com.golancer.data.enums.SourceType;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Component
public class ContractSourceResolverFactory {

	private final Map<SourceType, ContractSourceResolver> resolvers;

	public ContractSourceResolverFactory(List<ContractSourceResolver> resolvers) {
		this.resolvers = resolvers.stream()
				.collect(Collectors.toMap(ContractSourceResolver::getSourceType, r -> r));
	}

	public ContractSourceResolver getResolver(SourceType sourceType) {
		ContractSourceResolver resolver = resolvers.get(sourceType);

		if (resolver == null) {
			throw new IllegalStateException("No resolver registered for source type: " + sourceType);
		}

		return resolver;
	}

}

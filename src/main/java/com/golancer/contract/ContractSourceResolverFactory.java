package com.golancer.contract;

import com.golancer.data.enums.SourceType;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Factory class aggregating polymorphic contract source resolution implementations via internal Map layout lookups.
 */
@Component
public class ContractSourceResolverFactory {

	private final Map<SourceType, ContractSourceResolver> resolvers;

	public ContractSourceResolverFactory(List<ContractSourceResolver> resolvers) {
		this.resolvers = resolvers.stream()
				.collect(Collectors.toMap(ContractSourceResolver::getSourceType, r -> r));
	}

	/**
	 * Picks up and supplies the unique Strategy mapper aligned directly to the provided runtime {@link SourceType}.
	 *
	 * @param sourceType structural category discriminator token
	 * @return active structural {@link ContractSourceResolver} algorithm component
	 * @throws IllegalStateException if an unmapped discriminator value targets factory collection bounds
	 */
	public ContractSourceResolver getResolver(SourceType sourceType) {
		ContractSourceResolver resolver = resolvers.get(sourceType);

		if (resolver == null) {
			throw new IllegalStateException("No resolver registered for source type: " + sourceType);
		}

		return resolver;
	}

}

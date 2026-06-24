package com.golancer.data.model;

import com.golancer.data.enums.SourceType;
import com.golancer.data.enums.ContractStatus;
import lombok.*;

import java.math.BigDecimal;
import java.sql.Timestamp;

@Getter
@Setter
@Builder
@ToString
@NoArgsConstructor
@AllArgsConstructor
public class Contract {

	private Long id;

	private SourceType sourceType;

	private Long sourceId;

	private Long clientId;

	private Long freelancerId;

	private BigDecimal agreedPrice;

	private ContractStatus status;

	private Timestamp createdAt;

}

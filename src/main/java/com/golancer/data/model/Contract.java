package com.golancer.data.model;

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

	private Long applicationId;

	private Long orderId;

	private BigDecimal agreedPrice;

	private ContractStatus status;

	private Timestamp createAt;

}

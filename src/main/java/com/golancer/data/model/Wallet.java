package com.golancer.data.model;

import lombok.*;

import java.math.BigDecimal;
import java.sql.Timestamp;

@Getter
@Setter
@ToString
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class Wallet {

	private Long id;

	private Long userId;

	private String cardNumber;

	private BigDecimal balance;

	private Timestamp createdAt;

}

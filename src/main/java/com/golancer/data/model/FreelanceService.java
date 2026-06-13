package com.golancer.data.model;

import com.golancer.data.enums.Language;
import com.golancer.data.enums.ServiceStatus;
import lombok.*;

import java.math.BigDecimal;
import java.sql.Timestamp;

@Getter
@Setter
@Builder
@ToString
@NoArgsConstructor
@AllArgsConstructor
public class FreelanceService {

	private Long id;

	private String title;

	private String description;

	private Long freelancerId;

	private BigDecimal hourlyRate;

	private ServiceStatus status;

	private Timestamp createdAt;

	private Language language;

}

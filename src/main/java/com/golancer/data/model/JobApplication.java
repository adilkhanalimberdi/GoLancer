package com.golancer.data.model;

import com.golancer.data.enums.SubmissionStatus;
import lombok.*;

import java.math.BigDecimal;
import java.sql.Timestamp;

@Getter
@Setter
@Builder
@ToString
@NoArgsConstructor
@AllArgsConstructor
public class JobApplication {

	private Long id;

	private Long jobId;

	private Long freelancerId;

	private String coverLetter;

	private BigDecimal proposedPrice;

	private SubmissionStatus status;

	private Timestamp createdAt;

}

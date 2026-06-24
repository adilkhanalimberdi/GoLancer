package com.golancer.data.model;

import com.golancer.data.enums.SubmissionStatus;
import lombok.*;

import java.sql.Timestamp;

@Getter
@Setter
@Builder
@ToString
@NoArgsConstructor
@AllArgsConstructor
public class OfferOrder {

	private Long id;

	private Long offerId;

	private Long clientId;

	private Integer estimatedHours;

	private SubmissionStatus status;

	private Timestamp createdAt;

}

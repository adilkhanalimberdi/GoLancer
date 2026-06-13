package com.golancer.data.model;

import com.golancer.data.enums.ExperienceLevel;
import com.golancer.data.enums.JobStatus;
import com.golancer.data.enums.JobType;
import com.golancer.data.enums.Language;
import lombok.*;

import java.math.BigDecimal;
import java.sql.Timestamp;

@Getter
@Setter
@Builder
@ToString
@NoArgsConstructor
@AllArgsConstructor
public class ClientJob {

	private Long id;

	private String title;

	private String description;

	private Long clientId;

	private JobType jobType;

	private ExperienceLevel experienceLevel;

	private BigDecimal budget;

	private JobStatus status;

	private Timestamp createdAt;

	private Language language;

}

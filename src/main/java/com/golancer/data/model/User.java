package com.golancer.data.model;

import com.golancer.data.enums.Language;
import com.golancer.data.enums.UserRole;
import lombok.*;

import java.sql.Timestamp;

@Getter
@Setter
@Builder
@ToString
@NoArgsConstructor
@AllArgsConstructor
public class User {

	private Long id;

	private String name;

	private String email;

	private String password;

	private UserRole role;

	private Timestamp createdAt;

	private Language preferredLanguage;

	private Boolean isActive;

}

package com.golancer.dto.user;

import com.golancer.data.enums.Language;
import com.golancer.data.enums.UserRole;
import lombok.*;

@Getter
@Setter
@ToString
@NoArgsConstructor
@AllArgsConstructor
public class UserCreateDto {
	private String name;
	private String email;
	private String password;
	private UserRole role;
	private Language preferredLanguage;
}

package com.golancer.data.model;

import com.golancer.data.enums.UserRole;
import lombok.Getter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;

@Getter
public class CustomUserDetails implements UserDetails {

	private final Long id;
	private final String name;
	private final String email;
	private final String password;
	private final UserRole role;
	private final Collection<? extends GrantedAuthority> authorities;
	private final boolean active;

	public CustomUserDetails(User user) {
		this.id = user.getId();
		this.name = user.getName();
		this.email = user.getEmail();
		this.password = user.getPassword();
		this.role = user.getRole();
		this.authorities = List.of(new SimpleGrantedAuthority("ROLE_" + user.getRole().name()));
		this.active = user.getIsActive();
	}

	@Override
	public String getUsername() {
		return email;
	}

	@Override
	public boolean isEnabled() {
		return active;
	}

	@Override
	public boolean isAccountNonExpired() {
		return true;
	}

	@Override
	public boolean isAccountNonLocked() {
		return true;
	}

	@Override
	public boolean isCredentialsNonExpired() {
		return true;
	}

}

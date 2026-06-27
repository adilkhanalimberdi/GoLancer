package com.golancer.handler;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.Set;

@Component
public class AuthenticationSuccessHandler implements org.springframework.security.web.authentication.AuthenticationSuccessHandler {

	@Override
	public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response, Authentication authentication) throws IOException {
		Set<String> roles = AuthorityUtils.authorityListToSet(authentication.getAuthorities());

		if (roles.contains("ROLE_ADMIN")) {
			response.sendRedirect(request.getContextPath() + "/admin/users");
		} else if (roles.contains("ROLE_CLIENT")) {
			response.sendRedirect(request.getContextPath() + "/services");
		} else if (roles.contains("ROLE_FREELANCER")) {
			response.sendRedirect(request.getContextPath() + "/jobs");
		} else {
			response.sendRedirect(request.getContextPath() + "/index");
		}
	}

}

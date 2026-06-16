package com.golancer.config;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;

import java.io.IOException;
import java.util.Set;

public class CustomSuccessHandler implements AuthenticationSuccessHandler {

	@Override
	public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response, Authentication authentication) throws IOException, ServletException {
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

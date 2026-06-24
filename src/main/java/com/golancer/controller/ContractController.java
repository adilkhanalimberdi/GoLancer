package com.golancer.controller;

import com.golancer.dto.contract.ContractSummaryDto;
import com.golancer.data.model.CustomUserDetails;
import com.golancer.service.ContractService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.nio.file.AccessDeniedException;
import java.util.List;

@Slf4j
@Controller
@RequiredArgsConstructor
public class ContractController {

	private final ContractService contractService;

	@GetMapping("/contracts")
	@PreAuthorize("hasAnyRole('CLIENT', 'FREELANCER')")
	public String showContractsPage(
			@RequestParam(name = "filter", defaultValue = "ALL") String filter,
			@AuthenticationPrincipal CustomUserDetails userDetails,
			Model model
	) throws AccessDeniedException {
		List<ContractSummaryDto> contracts = contractService.getContractsBasedOnRole(userDetails.getId(), filter, userDetails.getRole());

		model.addAttribute("filter", filter);
		model.addAttribute("contracts", contracts);
		return switch (userDetails.getRole()) {
			case CLIENT -> "client/client-contracts";
			case FREELANCER -> "freelancer/freelancer-contracts";
			default -> throw new AccessDeniedException("Unsupported role for contracts page");
		};
	}

}

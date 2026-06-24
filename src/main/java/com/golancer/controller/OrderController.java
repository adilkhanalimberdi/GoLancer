package com.golancer.controller;

import com.golancer.data.model.CustomUserDetails;
import com.golancer.data.model.PageResult;
import com.golancer.dto.offerOrder.OrderPreviewDto;
import com.golancer.service.OfferOrderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Slf4j
@Controller
@RequiredArgsConstructor
@RequestMapping("/orders")
public class OrderController {

	private final OfferOrderService offerOrderService;

	@GetMapping
	@PreAuthorize("hasRole('CLIENT')")
	public String showMyOrdersPage(
			@RequestParam(name = "page", defaultValue = "0") int pageIndex,
			@AuthenticationPrincipal CustomUserDetails clientDetails,
			Model model
	) {
		PageResult<OrderPreviewDto> result = offerOrderService.getOrderPreviewsByClientId(clientDetails.getId(), pageIndex);

		model.addAttribute("orders", result.getContent());
		model.addAttribute("page", result.getCurrentPage());
		model.addAttribute("pageSize", result.getPageSize());
		model.addAttribute("totalPages", result.getTotalPages());
		model.addAttribute("totalElements", result.getTotalElements());
		model.addAttribute("currentPage", result.getCurrentPage());
		return "client/client-orders";
	}

	@PostMapping("/{id}/confirm")
	@PreAuthorize("hasRole('FREELANCER')")
	public String confirmOrder(
			@PathVariable(name = "id") Long id,
			@AuthenticationPrincipal CustomUserDetails freelancerDetails,
			RedirectAttributes redirectAttributes
	) {
		offerOrderService.confirmOrder(id, freelancerDetails.getId());
		redirectAttributes.addFlashAttribute("toastType", "success");
		redirectAttributes.addFlashAttribute("toastMessage", "You have successfully confirmed order");
		return "redirect:/services/my";
	}

	@PostMapping("/{id}/reject")
	@PreAuthorize("hasRole('FREELANCER')")
	public String rejectOrder(
			@PathVariable(name = "id") Long id,
			@AuthenticationPrincipal CustomUserDetails freelancerDetails,
			RedirectAttributes redirectAttributes) {
		offerOrderService.rejectOrder(id, freelancerDetails.getId());
		redirectAttributes.addFlashAttribute("toastType", "success");
		redirectAttributes.addFlashAttribute("toastMessage", "You have successfully rejected order");
		return "redirect:/services/my";
	}

}

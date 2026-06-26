package com.golancer.controller;

import com.golancer.data.model.*;
import com.golancer.dto.freelanceOffer.OfferSummaryDto;
import com.golancer.dto.offerOrder.OrderCustomerPreviewDto;
import com.golancer.dto.freelanceOffer.OfferCreateDto;
import com.golancer.dto.freelanceOffer.OfferPreviewDto;
import com.golancer.service.FreelanceOfferService;
import com.golancer.service.OfferOrderService;
import com.golancer.service.UserService;
import com.golancer.util.ServiceUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;
import java.util.Locale;
import java.util.Map;

@Slf4j
@Controller
@RequiredArgsConstructor
@RequestMapping("/services")
public class FreelanceOfferController {

	private final FreelanceOfferService freelanceOfferService;
	private final OfferOrderService offerOrderService;
	private final UserService userService;
	private final ServiceUtils serviceUtils;

	@GetMapping
	@PreAuthorize("hasRole('CLIENT')")
	public String showServicesNewPage(
			@RequestParam(name = "q", defaultValue = "") String q,
			@RequestParam(name = "sort", defaultValue = "newest") String sort,
			@RequestParam(name = "page", defaultValue = "0") int pageIndex,
			Locale locale,
			Model model
	) {
		PageResult<OfferPreviewDto> result = freelanceOfferService.getFilteredOfferPreviewsPaged(q, sort, locale.getLanguage(), pageIndex);

		model.addAttribute("q", q);
		model.addAttribute("sort", sort);
		model.addAttribute("services", result.getContent());
		model.addAttribute("page", result.getCurrentPage());
		model.addAttribute("pageSize", result.getPageSize());
		model.addAttribute("currentPage", result.getCurrentPage());
		model.addAttribute("totalElements", result.getTotalElements());
		model.addAttribute("totalPages", result.getTotalPages());
		model.addAttribute("serviceUtils", serviceUtils);
		return "freelancer/services";
	}

	@GetMapping("/{id}")
	@PreAuthorize("hasRole('CLIENT')")
	public String showServiceDetailPage(
			@PathVariable(name = "id") Long offerId,
			@AuthenticationPrincipal CustomUserDetails clientDetails,
			Model model
	) {
		FreelanceOffer offer = freelanceOfferService.getFreelanceOffer(offerId);
		User freelancer = userService.getUser(offer.getFreelancerId());
		OfferOrder order = offerOrderService.getOrder(offerId, clientDetails.getId());

		model.addAttribute("service", offer);
		model.addAttribute("freelancer", freelancer);
		model.addAttribute("order", order);
		model.addAttribute("serviceUtils", serviceUtils);
		return "freelancer/service-details";
	}

	@PostMapping("/{id}/order")
	@PreAuthorize("hasRole('CLIENT')")
	public String serviceOrder(
			@PathVariable(name = "id") Long offerId,
			@RequestParam(name = "estimatedHours") Integer estimatedHours,
			@AuthenticationPrincipal CustomUserDetails clientDetails,
			RedirectAttributes redirectAttributes
	) {
		offerOrderService.createOrder(offerId, clientDetails.getId(), estimatedHours);
		redirectAttributes.addFlashAttribute("toastType", "success");
		redirectAttributes.addFlashAttribute("toastMessage", "Your order has been placed successfully!");
		return "redirect:/services/" + offerId;
	}

	@GetMapping("/new")
	@PreAuthorize("hasRole('FREELANCER')")
	public String showServicesNewPage() {
		return "freelancer/post-service";
	}

	@GetMapping("/my")
	@PreAuthorize("hasRole('FREELANCER')")
	public String showMyServicesPage(
			@AuthenticationPrincipal CustomUserDetails freelancerDetails,
			Model model
	) {
		Map<OfferSummaryDto, List<OrderCustomerPreviewDto>> servicesWithCustomers =
				offerOrderService.getServicesWithCustomersByFreelancerId(freelancerDetails.getId());

		model.addAttribute("services", servicesWithCustomers);
		return "freelancer/my-services";

	}

	@PostMapping("/new")
	@PreAuthorize("hasRole('FREELANCER')")
	public String newOffer(
			@ModelAttribute OfferCreateDto dto,
			@AuthenticationPrincipal CustomUserDetails freelancerDetails,
			RedirectAttributes redirectAttributes
	) {

		try {
			freelanceOfferService.createFreelanceOffer(freelancerDetails.getId(), dto);
			redirectAttributes.addFlashAttribute("success", true);
		} catch (Exception e) {
			redirectAttributes.addFlashAttribute("error", true);
			log.error("Failed to create offer: {}", e.getMessage());
		}

		return "redirect:/services/my";
	}

}

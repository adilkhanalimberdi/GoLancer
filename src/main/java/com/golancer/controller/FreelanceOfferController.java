package com.golancer.controller;

import com.golancer.dto.freelanceOffer.OfferPreviewDto;
import com.golancer.service.FreelanceOfferService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;
import java.util.Locale;

@Slf4j
@Controller
@RequiredArgsConstructor
public class FreelanceOfferController {

	private final FreelanceOfferService freelanceOfferService;

	@GetMapping("/services")
	public String showServicesNewPage(
			@RequestParam(name = "q", defaultValue = "") String q,
			@RequestParam(name = "sort", defaultValue = "newest") String sort,
			Locale locale,
			Model model
	) {
		List<OfferPreviewDto> previews = freelanceOfferService.getFilteredFreelanceOffers(q, sort, locale.getLanguage());

//		log.info("q={}, sort={}, lang={}", q, sort, locale.getLanguage());

		model.addAttribute("q", q);
		model.addAttribute("sort", sort);
		model.addAttribute("services", previews);
		return "freelancer/freelance-offers";
	}

	@GetMapping("/services/new")
	public String showServicesNewPage() {
		return "freelancer/post-freelance-offer";
	}

	@PostMapping("/services/new")
	public String newOffer(Model model) {
		return "redirect:/offers";
	}

}

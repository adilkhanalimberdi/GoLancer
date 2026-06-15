package com.golancer.controller;

import com.golancer.service.FreelanceOfferService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;

@Controller
@RequiredArgsConstructor
public class FreelanceOfferController {

	private final FreelanceOfferService freelanceOfferService;

	@GetMapping("/offers")
	public String offers(Model model) {
		return "freelancer/freelance-offers";
	}

	@PostMapping("/offers/new")
	public String newOffer(Model model) {
		return "redirect:/offers";
	}

}

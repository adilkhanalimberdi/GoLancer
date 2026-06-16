package com.golancer.controller;

import com.golancer.service.ClientJobService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;

@Controller
@RequiredArgsConstructor
public class ClientJobController {

	private final ClientJobService clientJobService;

	@GetMapping("/jobs")
	public String showJobsPage(Model model) {
		return "client/client-jobs";
	}

	@PostMapping("/jobs/new")
	public String newJob(Model model) {
		return "redirect:/jobs";
	}

}

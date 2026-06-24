package com.golancer.controller;

import com.golancer.data.enums.ExperienceLevel;
import com.golancer.data.enums.JobType;
import com.golancer.data.model.ClientJob;
import com.golancer.data.model.CustomUserDetails;
import com.golancer.data.model.PageResult;
import com.golancer.data.model.User;
import com.golancer.dto.jobApplication.ApplicantPreviewDto;
import com.golancer.dto.clientJob.JobPreviewDto;
import com.golancer.dto.clientJob.JobSummaryDto;
import com.golancer.dto.clientJob.JobCreateDto;
import com.golancer.dto.jobApplication.ApplicationCreateDto;
import com.golancer.notification.ToastNotificationService;
import com.golancer.service.ClientJobService;
import com.golancer.service.JobApplicationService;
import com.golancer.service.UserService;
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
@RequestMapping("/jobs")
public class ClientJobController {

	private final ClientJobService clientJobService;
	private final JobApplicationService jobApplicationService;
	private final UserService userService;
	private final ToastNotificationService toastNotificationService;

	@GetMapping
	@PreAuthorize("hasRole('FREELANCER')")
	public String showJobsPage(
			@RequestParam(name = "q", defaultValue = "") String q,
			@RequestParam(name = "sort", defaultValue = "newest") String sort,
			@RequestParam(name = "jobType", required = false) JobType type,
			@RequestParam(name = "experienceLevel", required = false) ExperienceLevel experienceLevel,
			@RequestParam(name = "page", defaultValue = "0") int pageIndex,
			Locale locale,
			Model model
	) {
		PageResult<JobPreviewDto> result = clientJobService.getFilteredClientJobsPaged(q, sort, locale.getLanguage(), experienceLevel, type, pageIndex);

		model.addAttribute("q", q);
		model.addAttribute("sort", sort);
		model.addAttribute("jobType", type);
		model.addAttribute("experienceLevel", experienceLevel);
		model.addAttribute("page", result.getCurrentPage());
		model.addAttribute("pageSize", result.getPageSize());
		model.addAttribute("currentPage", result.getCurrentPage());
		model.addAttribute("totalPages", result.getTotalPages());
		model.addAttribute("totalElements", result.getTotalElements());
		model.addAttribute("jobs", result.getContent());
		return "client/jobs";
	}

	@GetMapping("/{id}")
	@PreAuthorize("hasRole('FREELANCER')")
	public String showJobDetailsPage(
			@PathVariable(name = "id") Long id,
			@AuthenticationPrincipal CustomUserDetails freelancerDetails,
			Model model
	) {
		ClientJob job = clientJobService.getClientJob(id);
		User client = userService.getUser(job.getClientId());
		boolean alreadyApplied = jobApplicationService.hasFreelancerApplied(id, freelancerDetails.getId());

		model.addAttribute("job", job);
		model.addAttribute("client", client);
		model.addAttribute("alreadyApplied", alreadyApplied);
		return "client/job-details";
	}

	@PostMapping("/{id}/apply")
	@PreAuthorize("hasRole('FREELANCER')")
	public String applyToJob(
			@PathVariable(name = "id") Long id,
			@ModelAttribute ApplicationCreateDto dto,
			@AuthenticationPrincipal CustomUserDetails freelancerDetails,
			RedirectAttributes redirectAttributes
	) {
		jobApplicationService.createJobApplication(id, freelancerDetails.getId(), dto);
		toastNotificationService.sendSuccessToast(redirectAttributes, "You have applied to this job successfully!");
		return "redirect:/jobs/" + id;
	}

	@GetMapping("/new")
	@PreAuthorize("hasRole('CLIENT')")
	public String showNewJobPage() {
		return "client/post-job";
	}

	@GetMapping("/my")
	@PreAuthorize("hasRole('CLIENT')")
	public String showMyJobsPage(
			@AuthenticationPrincipal CustomUserDetails clientDetails,
			Model model
	) {
		Map<JobSummaryDto, List<ApplicantPreviewDto>> jobsWithApplicants = jobApplicationService.getJobsWithApplicationsByClientId(clientDetails.getId());
		model.addAttribute("jobs", jobsWithApplicants);
		return "client/my-jobs";
	}

	@PostMapping("/new")
	@PreAuthorize("hasRole('CLIENT')")
	public String postNewJob(
			@ModelAttribute JobCreateDto dto,
			@AuthenticationPrincipal CustomUserDetails clientDetails,
			RedirectAttributes redirectAttributes
	) {
		clientJobService.createClientJob(clientDetails.getId(), dto);
		toastNotificationService.sendSuccessToast(redirectAttributes, "You have created a new job successfully!");
		return "redirect:/jobs/my";
	}

}

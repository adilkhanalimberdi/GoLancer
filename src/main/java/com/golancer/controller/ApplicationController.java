package com.golancer.controller;

import com.golancer.data.model.CustomUserDetails;
import com.golancer.data.model.PageResult;
import com.golancer.dto.jobApplication.ApplicationPreviewDto;
import com.golancer.notification.ToastNotificationService;
import com.golancer.service.ContractService;
import com.golancer.service.JobApplicationService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequiredArgsConstructor
@RequestMapping("/applications")
public class ApplicationController {

	private final JobApplicationService jobApplicationService;
	private final ContractService contractService;
	private final ToastNotificationService toastNotificationService;

	@GetMapping
	@PreAuthorize("hasRole('FREELANCER')")
	public String showApplicationsPage(
			@RequestParam(name = "page", defaultValue = "0") Integer pageIndex,
			@AuthenticationPrincipal CustomUserDetails freelancerDetails,
			Model model
	) {
		PageResult<ApplicationPreviewDto> result = jobApplicationService.getApplicationsByFreelancerIdPaged(freelancerDetails.getId(), pageIndex);

		model.addAttribute("applications", result.getContent());
		model.addAttribute("page", result.getCurrentPage());
		model.addAttribute("pageSize", result.getPageSize());
		model.addAttribute("currentPage", result.getCurrentPage());
		model.addAttribute("totalElements", result.getTotalElements());
		model.addAttribute("totalPages", result.getTotalPages());
		return "freelancer/freelancer-applications";
	}

	@PostMapping("/{id}/accept")
	@PreAuthorize("hasRole('CLIENT')")
	public String acceptApplication(
			HttpServletRequest request,
			@PathVariable(name = "id") Long applicationId,
			@AuthenticationPrincipal CustomUserDetails clientDetails,
			RedirectAttributes redirectAttributes
	) {
		contractService.hireFreelancer(applicationId, clientDetails.getId());
		toastNotificationService.sendSuccessToast(request, redirectAttributes, "toast.success.application.accepted");
		return "redirect:/jobs/my";
	}

	@PostMapping("/{id}/reject")
	@PreAuthorize("hasRole('CLIENT')")
	public String rejectApplication(
			HttpServletRequest request,
			@PathVariable(name = "id") Long applicationId,
			@AuthenticationPrincipal CustomUserDetails clientDetails,
			RedirectAttributes redirectAttributes
	) {
		jobApplicationService.rejectApplication(clientDetails.getId(), applicationId);
		toastNotificationService.sendSuccessToast(request, redirectAttributes, "toast.success.application.rejected");
		return "redirect:/jobs/my";
	}

	@PostMapping("/{id}/delete")
	@PreAuthorize("hasRole('FREELANCER')")
	public String deleteApplication(
			HttpServletRequest request,
			@PathVariable(name = "id") Long applicationId,
			@AuthenticationPrincipal CustomUserDetails freelancerDetails,
			RedirectAttributes redirectAttributes
	) {
		jobApplicationService.deleteJobApplication(applicationId, freelancerDetails);
		toastNotificationService.sendSuccessToast(request, redirectAttributes, "toast.success.application.deleted");
		return "redirect:/applications";
	}

}

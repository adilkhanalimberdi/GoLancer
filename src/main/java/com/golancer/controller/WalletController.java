package com.golancer.controller;

import com.golancer.data.model.CustomUserDetails;
import com.golancer.dto.wallet.MoneyTransferDto;
import com.golancer.service.WalletService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;

@Slf4j
@Controller
@RequestMapping("/wallet")
@RequiredArgsConstructor
public class WalletController {

	private final WalletService walletService;

	@PostMapping
	@PreAuthorize("hasAnyRole('CLIENT', 'FREELANCER')")
	public String createWallet(@AuthenticationPrincipal CustomUserDetails userDetails) {
		walletService.createWallet(userDetails.getId());
		return "redirect:/settings/wallet";
	}

	@PostMapping("/link")
	@PreAuthorize("hasAnyRole('CLIENT', 'FREELANCER')")
	public String linkWallet(
			@AuthenticationPrincipal CustomUserDetails userDetails,
			@RequestParam(name = "cardNumber") String cardNumber
	) {
		walletService.linkWallet(userDetails.getId(), cardNumber);
		return "redirect:/settings/wallet";
	}

	@PostMapping("/deposit")
	@PreAuthorize("hasRole('CLIENT')")
	public String deposit(
			@RequestParam(name = "amount") BigDecimal amount,
			@AuthenticationPrincipal CustomUserDetails userDetails,
			RedirectAttributes redirectAttributes
	) {
		walletService.depositByUserId(userDetails.getId(), amount);
		redirectAttributes.addFlashAttribute("toastType", "success");
		redirectAttributes.addFlashAttribute("toastMessage", "You have successfully made a deposit to your wallet");
		return "redirect:/settings/wallet";
	}

	@PostMapping("/withdraw")
	@PreAuthorize("hasRole('FREELANCER')")
	public String withdraw(
			@RequestParam(name = "amount") BigDecimal amount,
			@AuthenticationPrincipal CustomUserDetails userDetails,
			RedirectAttributes redirectAttributes
	) {
		walletService.withdrawByUserId(userDetails.getId(), amount);
		redirectAttributes.addFlashAttribute("toastType", "success");
		redirectAttributes.addFlashAttribute("toastMessage", "You have successfully withdrawn money from your wallet");
		return "redirect:/settings/wallet";
	}

	@PostMapping("/transfer")
	@PreAuthorize("hasAnyRole('CLIENT', 'FREELANCER')")
	public String transferMoney(
			@ModelAttribute MoneyTransferDto dto,
			RedirectAttributes redirectAttributes
	) {
		walletService.transferMoney(dto);
		redirectAttributes.addFlashAttribute("toastType", "success");
		redirectAttributes.addFlashAttribute("toastMessage", "You have successfully transferred money!");
		return "redirect:/settings/wallet";
	}

}

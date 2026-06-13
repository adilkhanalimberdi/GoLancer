package com.golancer.controller;

import com.golancer.dao.ClientJobDao;
import com.golancer.dao.FreelanceServiceDao;
import com.golancer.dao.UserDao;
import com.golancer.data.model.User;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.sql.SQLException;

@Controller
@RequiredArgsConstructor
public class MainController {

	@Value("${spring.application.name}")
	private String applicationName;

	private final UserDao userDao;

	private final FreelanceServiceDao freelanceServiceDao;

	private final ClientJobDao clientJobDao;

	@GetMapping("/")
	public String index(Model model) throws SQLException {
		model.addAttribute("applicationName", applicationName);

		User user = userDao.findUserByEmail("adilkhan@gmail.com");
		System.out.println(freelanceServiceDao.findAll());
		System.out.println(clientJobDao.findAll());
		model.addAttribute("user", user);

		return "index";
	}

}

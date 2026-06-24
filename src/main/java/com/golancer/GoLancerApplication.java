package com.golancer;

import com.golancer.config.LocalDevConfig;
import org.springframework.boot.builder.SpringApplicationBuilder;

public class GoLancerApplication {

	public static void main(String[] args) {
		new SpringApplicationBuilder(LocalDevConfig.class)
				.properties("spring.main.allow-bean-definition-overriding=true")
				.run(args);
	}

}
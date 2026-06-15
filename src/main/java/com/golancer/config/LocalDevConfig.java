package com.golancer.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

@Configuration
@Import({WebConfig.class, AppConfig.class})
public class LocalDevConfig {
}

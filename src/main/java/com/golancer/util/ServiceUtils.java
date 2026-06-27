package com.golancer.util;

import org.springframework.stereotype.Component;

@Component("serviceUtils")
public class ServiceUtils {

	private final static int SIZE = 16;

	private long mod(Long serviceId) {
		if (serviceId == null) {
			return 1;
		}

		return ((serviceId - 1) % SIZE + 1);
	}

	public String getPreviewImage(Long serviceId) {
		return "/images/service-previews/thumbs/" + mod(serviceId) + ".jpg";
	}

	public String getLargeImage(Long serviceId) {
		return "/images/service-previews/large/" + mod(serviceId) + ".jpg";
	}

}

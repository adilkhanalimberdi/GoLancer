package com.golancer.util;

import com.golancer.data.enums.ProfileColor;
import org.springframework.stereotype.Component;

@Component
public class UserUtils {

	public ProfileColor getProfileColor(Long userId) {
		return ProfileColor.parseColor(userId);
	}

}

package com.golancer.data.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum ProfileColor {
	BLUE("bg-blue-300", "text-blue-700"),
	YELLOW("bg-yellow-300", "text-yellow-700"),
	GREEN("bg-green-300", "text-green-700"),
	RED("bg-red-300", "text-red-700"),
	PURPLE("bg-purple-300", "text-purple-700"),
	GRAY("bg-gray-300", "text-gray-700"),
	PINK("bg-pink-300", "text-pink-700"),;

	private final String primary;
	private final String secondary;

	public static ProfileColor parseColor(Long userId) {
		ProfileColor[] values = ProfileColor.values();
		return values[Math.floorMod(userId.intValue(), values.length)];
	}

}

package com.golancer.data.model;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.List;

@Getter
@AllArgsConstructor
public class PageResult<T> {

	private List<T> content;
	private Integer currentPage;
	private	Integer totalPages;
	private Long totalElements;
	private Integer pageSize;

	public static PageMeta calculate(long totalElements, int pageIndex, int pageSize) {
		int totalPages = (int) Math.ceil((double) totalElements / pageSize);
		int safePage = Math.max(0, Math.min(pageIndex, Math.max(0, totalPages - 1)));
		long offset = (long) pageIndex * pageSize;

		return new PageMeta(safePage, totalPages, offset);
	}

	public record PageMeta(int safePage, int totalPages, long offset) {}

}

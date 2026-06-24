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

}

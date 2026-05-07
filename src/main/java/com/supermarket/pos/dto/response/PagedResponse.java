package com.supermarket.pos.dto.response;

import java.util.List;

/**
 * Generic response DTO for paginated results.
 * Wraps a list of items with pagination metadata.
 *
 * @param <T> the type of content in the page
 */
public record PagedResponse<T>(
    List<T> content,
    int page,
    int size,
    long totalElements,
    int totalPages
) {
}

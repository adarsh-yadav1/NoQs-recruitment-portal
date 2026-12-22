package com.noqs.hireflow.common.api;

import java.util.List;

/**
 * Standard paginated list wrapper matching the NoQs HireFlow API Contract:
 * {@code {"items":[],"page":0,"size":20,"total":0}}.
 */
public record PageResponse<T>(List<T> items, int page, int size, long total) {
}

package pl.lotnisko.backend.dto;

import java.util.List;

public record PageResponse<T>(int page, int size, List<T> content,
                              long totalElements, long totalPages) {
    public static <T> PageResponse<T> of(int page, int size, List<T> content, long totalElements) {
        long totalPages = totalElements / size + (totalElements % size == 0 ? 0 : 1);
        return new PageResponse<>(page, size, List.copyOf(content), totalElements, totalPages);
    }
}

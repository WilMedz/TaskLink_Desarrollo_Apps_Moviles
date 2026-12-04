package com.tasklink.backend.api;

import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

public record ApiPage<T>(List<T> items, int page, int size, long totalItems, int totalPages) {

    public static PageRequest request(int page, int size) {
        if (page < 0 || size < 1 || size > 100 || (long) page * size > Integer.MAX_VALUE) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La página y el tamaño solicitado no son válidos.");
        }
        return PageRequest.of(page, size);
    }

    public static <T> ApiPage<T> from(Page<T> page) {
        return new ApiPage<>(
                page.getContent(), page.getNumber(), page.getSize(), page.getTotalElements(), page.getTotalPages()
        );
    }
}

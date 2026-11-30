package com.apulia.bookservice.dto;

import com.apulia.bookservice.model.Book;

import java.time.Instant;

public record BookAuditSnapshot(
        Integer id,
        String title,
        String author,
        String publisher,
        Instant createdAt,
        Instant updatedAt,
        String createdBy,
        String updatedBy,
        Instant deletedAt) {

    public static BookAuditSnapshot from(Book book) {
        return new BookAuditSnapshot(
                book.getId(),
                book.getTitle(),
                book.getAuthor(),
                book.getPublisher(),
                book.getCreatedAt(),
                book.getUpdatedAt(),
                book.getCreatedBy(),
                book.getUpdatedBy(),
                book.getDeletedAt());
    }
}

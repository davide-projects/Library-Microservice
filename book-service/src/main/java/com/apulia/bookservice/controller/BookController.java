package com.apulia.bookservice.controller;

import com.apulia.bookservice.dto.BookDTO;
import com.apulia.bookservice.dto.BookPatchDTO;
import com.apulia.bookservice.model.Book;
import com.apulia.bookservice.service.BookService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/book")
public class BookController {

    private final BookService bookService;

    public BookController(BookService bookService) {
        this.bookService = bookService;
    }

    // -------------------------
    // MAPPER
    // -------------------------
    private BookDTO toDTO(Book book) {
        return new BookDTO(
                book.getId(),
                book.getTitle(),
                book.getAuthor(),
                book.getPublisher()
        );
    }

    private Book toEntity(BookDTO dto) {
        return new Book(
                dto.getTitle(),
                dto.getAuthor(),
                dto.getPublisher()
        );
    }

    // -------------------------
    // GET ALL
    // -------------------------
    @GetMapping
    @PreAuthorize("hasRole('ADMIN') or (!#p0 and hasRole('USER'))")
    public ResponseEntity<List<BookDTO>> getAllBooks(
            @RequestParam(defaultValue = "false") boolean includeDeleted) {
        List<BookDTO> dtos = bookService.getAllBooks(includeDeleted)
                .stream()
                .map(this::toDTO)
                .toList();

        return ResponseEntity.ok(dtos);
    }

    // -------------------------
    // GET BY ID
    // -------------------------
    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or (!#p1 and hasRole('USER'))")
    public ResponseEntity<BookDTO> getBookById(
            @PathVariable("id") int id,
            @RequestParam(defaultValue = "false") boolean includeDeleted) {
        return ResponseEntity.ok(toDTO(bookService.getBookById(id, includeDeleted)));
    }

    // -------------------------
    // CREATE
    // -------------------------
    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<BookDTO> addBook(@Valid @RequestBody BookDTO dto) {
        Book saved = bookService.addBook(toEntity(dto));
        URI location = URI.create("/book/" + saved.getId());
        return ResponseEntity.created(location).body(toDTO(saved));
    }

    // -------------------------
    // UPDATE (PUT)
    // -------------------------
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<BookDTO> updateBook(
            @PathVariable("id") int id,
            @Valid @RequestBody BookDTO dto) {

        Book updated = bookService.updateBook(id, toEntity(dto));
        return ResponseEntity.ok(toDTO(updated));
    }

    // -------------------------
    // PARTIAL UPDATE (PATCH)
    // -------------------------
    @PatchMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<BookDTO> patchBook(
            @PathVariable("id") int id,
            @Valid @RequestBody BookPatchDTO patch) {

        Book updated = bookService.patchBook(id, patch);
        return ResponseEntity.ok(toDTO(updated));
    }

    // -------------------------
    // DELETE
    // -------------------------
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deleteBook(@PathVariable("id") int id) {
        bookService.deleteBook(id);
        return ResponseEntity.noContent().build();
    }

    // -------------------------
    // SEARCH
    // -------------------------
    @GetMapping("/search")
    @PreAuthorize("hasRole('ADMIN') or (!#p2 and hasRole('USER'))")
    public ResponseEntity<List<BookDTO>> searchBooks(
            @RequestParam(value = "title", required = false) String title,
            @RequestParam(value = "author", required = false) String author,
            @RequestParam(defaultValue = "false") boolean includeDeleted) {

        List<BookDTO> dtos = bookService.searchByAuthorAndTitle(author, title, includeDeleted)
                .stream()
                .map(this::toDTO)
                .toList();

        return ResponseEntity.ok(dtos);
    }
}

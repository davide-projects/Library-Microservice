package com.apulia.bookservice.service;

import com.apulia.bookservice.client.LoanServiceClient;
import com.apulia.bookservice.model.Book;
import com.apulia.bookservice.repository.BookRepository;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class BookServiceTest {

    @Test
    void bookQueriesExcludeDeletedRecordsUnlessExplicitlyRequested() {
        BookRepository repository = mock(BookRepository.class);
        LoanServiceClient loanServiceClient = mock(LoanServiceClient.class);
        when(repository.findAllForVisibility(false)).thenReturn(List.of());
        when(repository.findAllForVisibility(true)).thenReturn(List.of());
        BookService service = new BookService(repository, loanServiceClient);

        assertThat(service.getAllBooks()).isEmpty();
        assertThat(service.getAllBooks(true)).isEmpty();

        verify(repository).findAllForVisibility(false);
        verify(repository).findAllForVisibility(true);
    }

    @Test
    void bookSearchPassesTheRequestedVisibilityToTheRepository() {
        BookRepository repository = mock(BookRepository.class);
        LoanServiceClient loanServiceClient = mock(LoanServiceClient.class);
        when(repository.searchByAuthor("Author", false)).thenReturn(List.of(new Book()));
        when(repository.searchByTitle("Title", true)).thenReturn(List.of(new Book()));
        BookService service = new BookService(repository, loanServiceClient);

        assertThat(service.searchByAuthorAndTitle("Author", null)).hasSize(1);
        assertThat(service.searchByAuthorAndTitle(null, "Title", true)).hasSize(1);

        verify(repository).searchByAuthor("Author", false);
        verify(repository).searchByTitle("Title", true);
    }

    @Test
    void deleteBookMarksTheBookDeletedWithoutRemovingIt() {
        BookRepository repository = mock(BookRepository.class);
        LoanServiceClient loanServiceClient = mock(LoanServiceClient.class);
        Book book = new Book(1, "Title", "Author", "Publisher");
        when(repository.findByIdAndDeletedAtIsNull(1)).thenReturn(Optional.of(book));
        when(loanServiceClient.hasActiveLoan(1)).thenReturn(false);
        BookService service = new BookService(repository, loanServiceClient);

        service.deleteBook(1);

        assertThat(book.getDeletedAt()).isNotNull();
        verify(repository).save(book);
        verify(repository, never()).delete(book);
    }

    @Test
    void deleteBookIsRejectedWhenItHasAnActiveLoan() {
        BookRepository repository = mock(BookRepository.class);
        LoanServiceClient loanServiceClient = mock(LoanServiceClient.class);
        Book book = new Book(1, "Title", "Author", "Publisher");
        when(repository.findByIdAndDeletedAtIsNull(1)).thenReturn(Optional.of(book));
        when(loanServiceClient.hasActiveLoan(1)).thenReturn(true);
        BookService service = new BookService(repository, loanServiceClient);

        ResponseStatusException exception = org.junit.jupiter.api.Assertions.assertThrows(
                ResponseStatusException.class, () -> service.deleteBook(1));

        assertThat(exception.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        verify(repository, never()).save(book);
        verify(repository, never()).delete(book);
    }
}

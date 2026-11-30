package com.apulia.bookservice.service;

import com.apulia.bookservice.model.Book;
import com.apulia.bookservice.repository.BookRepository;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class BookServiceTest {

    @Test
    void deleteBookMarksTheBookDeletedWithoutRemovingIt() {
        BookRepository repository = mock(BookRepository.class);
        Book book = new Book(1, "Title", "Author", "Publisher");
        when(repository.findById(1)).thenReturn(Optional.of(book));
        BookService service = new BookService(repository);

        service.deleteBook(1);

        assertThat(book.getDeletedAt()).isNotNull();
        verify(repository).save(book);
        verify(repository, never()).delete(book);
    }
}

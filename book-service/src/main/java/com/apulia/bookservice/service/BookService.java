package com.apulia.bookservice.service;

import com.apulia.bookservice.dto.BookPatchDTO;
import com.apulia.bookservice.exception.BookNotFoundException;
import com.apulia.bookservice.exception.SearchException;
import com.apulia.bookservice.client.LoanServiceClient;
import com.apulia.bookservice.model.Book;
import com.apulia.bookservice.repository.BookRepository;
import io.github.resilience4j.bulkhead.annotation.Bulkhead;
import io.github.resilience4j.ratelimiter.annotation.RateLimiter;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

/**
 * Servizio di catalogo libri (book-service).
 *
 * <p>Orchestra le letture e scritture sul repository JPA di {@link Book}.
 * Le letture di catalogo ({@code getAllBooks}, {@code getBookById}) sono
 * memorizzate in cache Redis (Fase E4) per ridurre i carichi sul database;
 * le scritture invalidano le voci cache interessate. Le annotazioni
 * {@code @RateLimiter} e {@code @Bulkhead} di Resilience4j restano applicate
 * per la protezione inbound del servizio.</p>
 */
@Service
public class BookService {

    private final BookRepository bookRepository;
    private final LoanServiceClient loanServiceClient;

    public BookService(BookRepository bookRepository, LoanServiceClient loanServiceClient) {
        this.bookRepository = bookRepository;
        this.loanServiceClient = loanServiceClient;
    }

    @Transactional(readOnly = true)
    @Bulkhead(name = "bookService")
    @RateLimiter(name = "bookService")
    public List<Book> getAllBooks() {
        return getAllBooks(false);
    }

    /**
     * Restituisce tutti i libri, opzionalmente includendo quelli eliminati
     * logicamente. Risultato memorizzato in cache Redis per ridurre le query
     * ripetute sul catalogo.
     *
     * @param includeDeleted se true include anche i record con deleted_at valorizzato
     */
    @Transactional(readOnly = true)
    @Bulkhead(name = "bookService")
    @RateLimiter(name = "bookService")
    @Cacheable(value = "books", key = "'all:' + #includeDeleted")
    public List<Book> getAllBooks(boolean includeDeleted) {
        return bookRepository.findAllForVisibility(includeDeleted);
    }

    @Transactional(readOnly = true)
    @Bulkhead(name = "bookService")
    @RateLimiter(name = "bookService")
    public Book getBookById(Integer id) {
        return getBookById(id, false);
    }

    /**
     * Restituisce un libro per ID, escludendo i record eliminati logicamente
     * salvo richiesta esplicita. Risultato memorizzato in cache Redis.
     *
     * @param id             identificativo del libro
     * @param includeDeleted se true include anche i record con deleted_at valorizzato
     */
    @Transactional(readOnly = true)
    @Bulkhead(name = "bookService")
    @RateLimiter(name = "bookService")
    @Cacheable(value = "books", key = "'book:' + #id + ':' + #includeDeleted")
    public Book getBookById(Integer id, boolean includeDeleted) {
        return (includeDeleted
                ? bookRepository.findById(id)
                : bookRepository.findByIdAndDeletedAtIsNull(id))
                .orElseThrow(() -> new BookNotFoundException(id));
    }

    /**
     * Crea un nuovo libro. Invalida l'intera cache del catalogo perché
     * le liste e i dettagli potrebbero essere cambiati.
     */
    @Transactional
    @Bulkhead(name = "bookService")
    @RateLimiter(name = "bookService")
    @CacheEvict(value = "books", allEntries = true)
    public Book addBook(Book book) {
        return bookRepository.save(book);
    }

    /**
     * Aggiorna completamente un libro esistente. Invalida l'intera cache
     * del catalogo.
     */
    @Transactional
    @Bulkhead(name = "bookService")
    @RateLimiter(name = "bookService")
    @CacheEvict(value = "books", allEntries = true)
    public Book updateBook(int id, Book book) {
        Book existingBook = getBookById(id);

        existingBook.setTitle(book.getTitle());
        existingBook.setAuthor(book.getAuthor());
        existingBook.setPublisher(book.getPublisher());

        return bookRepository.save(existingBook);
    }

    /**
     * Aggiorna parzialmente un libro esistente. Invalida l'intera cache
     * del catalogo.
     */
    @Transactional
    @Bulkhead(name = "bookService")
    @RateLimiter(name = "bookService")
    @CacheEvict(value = "books", allEntries = true)
    public Book patchBook(int id, BookPatchDTO patch) {

        Book existingBook = getBookById(id);

        if (patch.getTitle() != null) {
            existingBook.setTitle(patch.getTitle().trim());
        }
        if (patch.getAuthor() != null) {
            existingBook.setAuthor(patch.getAuthor().trim());
        }
        if (patch.getPublisher() != null) {
            existingBook.setPublisher(patch.getPublisher().trim());
        }

        return bookRepository.save(existingBook);
    }

    /**
     * Esegue l'eliminazione logica di un libro (imposta deleted_at).
     * Invalida l'intera cache del catalogo affinché il libro non risulti
     * più disponibile nelle letture successive.
     */
    @Transactional
    @Bulkhead(name = "bookService")
    @RateLimiter(name = "bookService")
    @CacheEvict(value = "books", allEntries = true)
    public void deleteBook(int id) {
        Book existingBook = getBookById(id);
        if (loanServiceClient.hasActiveLoan(id)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Book cannot be deleted while active loans exist");
        }
        existingBook.markDeleted();
        bookRepository.save(existingBook);
    }

    @Transactional(readOnly = true)
    @Bulkhead(name = "bookService")
    @RateLimiter(name = "bookService")
    public List<Book> searchByAuthorAndTitle(String author, String title) {
        return searchByAuthorAndTitle(author, title, false);
    }

    @Transactional(readOnly = true)
    @Bulkhead(name = "bookService")
    @RateLimiter(name = "bookService")
    public List<Book> searchByAuthorAndTitle(String author, String title, boolean includeDeleted) {

        boolean hasAuthor = (author != null && !author.isBlank());
        boolean hasTitle  = (title != null && !title.isBlank());

        if (!hasAuthor && !hasTitle) {
            throw new SearchException("You must specify at least 'author' or 'title'");
        }

        List<Book> results;

        if (hasAuthor && !hasTitle) {
            results = bookRepository.searchByAuthor(author, includeDeleted);
        }
        else if (!hasAuthor) {
            results = bookRepository.searchByTitle(title, includeDeleted);
        }
        else {
            results = bookRepository.searchByAuthorAndTitle(author, title, includeDeleted);
        }

        if (results.isEmpty()) {
            throw new SearchException("No books found with the provided criteria");
        }

        return results;
    }
}

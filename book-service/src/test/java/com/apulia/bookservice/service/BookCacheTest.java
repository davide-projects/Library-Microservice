package com.apulia.bookservice.service;

import com.apulia.bookservice.dto.BookPatchDTO;
import org.junit.jupiter.api.Test;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.CacheEvict;

import java.lang.reflect.Method;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Test della configurazione della cache del catalogo (E4).
 *
 * <p>Verifica che le annotazioni {@code @Cacheable} e {@code @CacheEvict}
 * siano presenti sui metodi giusti di {@link BookService}. Le letture di
 * catalogo sono memorizzate in cache Redis; le scritture la invalidano.
 * Questo test non richiede infrastruttura esterna né contesto Spring.</p>
 */
class BookCacheTest {

    @Test
    void getAllBooksIsCacheable() throws Exception {
        Method method = BookService.class.getMethod("getAllBooks", boolean.class);
        assertThat(method.isAnnotationPresent(Cacheable.class)).isTrue();
        Cacheable annotation = method.getAnnotation(Cacheable.class);
        assertThat(annotation.value()).containsExactly("books");
        assertThat(annotation.key()).isEqualTo("'all:' + #includeDeleted");
    }

    @Test
    void getBookByIdIsCacheable() throws Exception {
        Method method = BookService.class.getMethod("getBookById", Integer.class, boolean.class);
        assertThat(method.isAnnotationPresent(Cacheable.class)).isTrue();
        Cacheable annotation = method.getAnnotation(Cacheable.class);
        assertThat(annotation.value()).containsExactly("books");
        assertThat(annotation.key()).isEqualTo("'book:' + #id + ':' + #includeDeleted");
    }

    @Test
    void writeMethodsEvictTheCache() throws Exception {
        assertThat(BookService.class.getMethod("addBook", com.apulia.bookservice.model.Book.class)
                .isAnnotationPresent(CacheEvict.class)).isTrue();
        assertThat(BookService.class.getMethod("updateBook", int.class, com.apulia.bookservice.model.Book.class)
                .isAnnotationPresent(CacheEvict.class)).isTrue();
        assertThat(BookService.class.getMethod("patchBook", int.class, BookPatchDTO.class)
                .isAnnotationPresent(CacheEvict.class)).isTrue();
        assertThat(BookService.class.getMethod("deleteBook", int.class)
                .isAnnotationPresent(CacheEvict.class)).isTrue();

        CacheEvict evict = BookService.class.getMethod("addBook", com.apulia.bookservice.model.Book.class)
                .getAnnotation(CacheEvict.class);
        assertThat(evict.value()).containsExactly("books");
        assertThat(evict.allEntries()).isTrue();
    }
}

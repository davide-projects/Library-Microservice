package com.apulia.bookservice.repository;

import com.apulia.bookservice.model.Book;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface BookRepository extends JpaRepository<Book, Integer> {

    @Query("SELECT book FROM book book WHERE (:includeDeleted = true OR book.deletedAt IS NULL)")
    List<Book> findAllForVisibility(@Param("includeDeleted") boolean includeDeleted);

    Optional<Book> findByIdAndDeletedAtIsNull(Integer id);

    @Query("""
            SELECT book FROM book book
            WHERE (:includeDeleted = true OR book.deletedAt IS NULL)
              AND LOWER(book.title) LIKE LOWER(CONCAT('%', :title, '%'))
            """)
    List<Book> searchByTitle(@Param("title") String title,
                             @Param("includeDeleted") boolean includeDeleted);

    @Query("""
            SELECT book FROM book book
            WHERE (:includeDeleted = true OR book.deletedAt IS NULL)
              AND LOWER(book.author) LIKE LOWER(CONCAT('%', :author, '%'))
            """)
    List<Book> searchByAuthor(@Param("author") String author,
                              @Param("includeDeleted") boolean includeDeleted);

    @Query("""
            SELECT book FROM book book
            WHERE (:includeDeleted = true OR book.deletedAt IS NULL)
              AND LOWER(book.author) LIKE LOWER(CONCAT('%', :author, '%'))
              AND LOWER(book.title) LIKE LOWER(CONCAT('%', :title, '%'))
            """)
    List<Book> searchByAuthorAndTitle(@Param("author") String author,
                                      @Param("title") String title,
                                      @Param("includeDeleted") boolean includeDeleted);
}

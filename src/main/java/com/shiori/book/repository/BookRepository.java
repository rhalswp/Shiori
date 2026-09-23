package com.shiori.book.repository;

import com.shiori.book.entity.Book;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface BookRepository extends JpaRepository<Book, Long> {

    List<Book> findAllByIsbnIn(
            Collection<String> isbns
    );
}
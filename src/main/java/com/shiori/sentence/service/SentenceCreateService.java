package com.shiori.sentence.service;

import com.shiori.book.entity.Book;
import com.shiori.book.repository.BookRepository;
import com.shiori.global.exception.BusinessException;
import com.shiori.global.exception.ErrorCode;
import com.shiori.sentence.dto.request.SentenceCreateRequest;
import com.shiori.sentence.dto.response.SentenceCreateResponse;
import com.shiori.sentence.entity.Sentence;
import com.shiori.sentence.repository.SentenceRepository;
import com.shiori.user.entity.User;
import com.shiori.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class SentenceCreateService {

    private final UserRepository userRepository;
    private final BookRepository bookRepository;
    private final SentenceRepository sentenceRepository;

    @Transactional
    public SentenceCreateResponse create(
            Long userId,
            SentenceCreateRequest request
    ) {
        User user = findUser(userId);
        Book book = findBook(request.bookId());

        Sentence sentence = Sentence.create(
                user,
                book,
                request.content().trim()
        );

        Sentence saved =
                sentenceRepository.save(sentence);

        return new SentenceCreateResponse(
                saved.getId()
        );
    }

    private User findUser(Long userId) {
        return userRepository
                .findByIdAndDeletedAtIsNull(userId)
                .orElseThrow(
                        () -> new BusinessException(
                                ErrorCode.USER_NOT_FOUND
                        )
                );
    }

    private Book findBook(Long bookId) {
        return bookRepository
                .findById(bookId)
                .orElseThrow(
                        () -> new BusinessException(
                                ErrorCode.BOOK_NOT_FOUND
                        )
                );
    }
}
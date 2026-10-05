package com.shiori.book.client;

/** 인증키나 외부 응답 원문을 포함하지 않는 도서 조회 오류. */
public class LibraryNaruException extends IllegalStateException {

    public LibraryNaruException(String message) {
        super(message);
    }
}

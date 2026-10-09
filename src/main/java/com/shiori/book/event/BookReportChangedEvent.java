package com.shiori.book.event;

// 찜 등 별도 기능도 도서 리포트의 원본 변경을 알릴 수 있도록 공통 이벤트 제공
public record BookReportChangedEvent(Long bookId) {
}

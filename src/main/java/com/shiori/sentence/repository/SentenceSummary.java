package com.shiori.sentence.repository;

public interface SentenceSummary {

    Long getId();
    String getContent();
    Long getAuthorId();
    String getAuthorNickname();
    Long getBookId();
    String getBookTitle();
}
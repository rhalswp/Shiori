package com.shiori.search.document;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.elasticsearch.annotations.Document;
import org.springframework.data.elasticsearch.annotations.Field;
import org.springframework.data.elasticsearch.annotations.FieldType;

import java.util.List;

@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor
@Document(indexName = "shiori-reviews")
public class ReviewSearchDocument {

    @Id
    private Long id;

    @Field(
            type = FieldType.Text,
            analyzer = "nori",
            searchAnalyzer = "nori"
    )
    private String title;

    @Field(type = FieldType.Keyword)
    private String titleExact;

    @Field(type = FieldType.Keyword)
    private String titleInitials;

    private Long bookId;

    @Field(
            type = FieldType.Text,
            analyzer = "nori",
            searchAnalyzer = "nori"
    )
    private String bookTitle;

    @Field(type = FieldType.Keyword)
    private String bookTitleExact;

    @Field(type = FieldType.Keyword)
    private String bookTitleInitials;

    private String bookAuthor;
    private String bookPublisher;
    private String bookThumbnailUrl;

    private String nickname;

    @Field(type = FieldType.Keyword)
    private String nicknameExact;

    private String content;
    private String thumbnailUrl;
    private List<String> hashtags;
}
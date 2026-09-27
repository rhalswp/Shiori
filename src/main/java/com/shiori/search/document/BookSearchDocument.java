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
@Document(indexName = "shiori-books")
public class BookSearchDocument {

    @Id
    private Long id;

    @Field(type = FieldType.Keyword)
    private String isbn;

    @Field(type = FieldType.Text, analyzer = "nori", searchAnalyzer = "nori")
    private String title;

    @Field(type = FieldType.Keyword)
    private String titleExact;

    @Field(type = FieldType.Keyword)
    private String titleInitials;

    @Field(type = FieldType.Text, analyzer = "nori", searchAnalyzer = "nori")
    private String author;

    @Field(type = FieldType.Keyword)
    private String authorExact;

    @Field(type = FieldType.Keyword)
    private String authorInitials;

    private String publisher;
    private String thumbnailUrl;

    @Field(type = FieldType.Long)
    private Long genreId;

    @Field(type = FieldType.Keyword)
    private String genreName;

    @Field(type = FieldType.Long)
    private List<Long> emotionIds;

    @Field(type = FieldType.Integer)
    private Integer reviewCount;

    @Field(type = FieldType.Integer)
    private Integer ratingSum;

    @Field(type = FieldType.Integer)
    private Integer ratingCount;

    @Field(type = FieldType.Integer)
    private Integer wishCount;

    @Field(type = FieldType.Integer)
    private Integer viewCount;

    private List<String> hashtags;

    // PR #28 추천 검색에서 도서 제목의 중간 포함 검색에 사용한다.
    @Field(type = FieldType.Keyword)
    private List<String> searchSuffixes;

    // 도서 검색 페이지의 저자 검색에 사용한다. 추천 검색 동작은 바꾸지 않는다.
    @Field(type = FieldType.Keyword)
    private List<String> authorSearchSuffixes;

    public BookSearchDocument(
            Long id,
            String title,
            String titleExact,
            String titleInitials,
            String author,
            String publisher,
            String thumbnailUrl,
            List<String> hashtags,
            List<String> searchSuffixes
    ) {
        this(
                id,
                null,
                title,
                titleExact,
                titleInitials,
                author,
                null,
                null,
                publisher,
                thumbnailUrl,
                null,
                null,
                List.of(),
                0,
                0,
                0,
                0,
                0,
                hashtags,
                searchSuffixes,
                List.of()
        );
    }

    public BookSearchDocument(
            Long id,
            String title,
            String titleExact,
            String titleInitials,
            String author,
            String publisher,
            String thumbnailUrl,
            List<String> hashtags
    ) {
        this(
                id,
                title,
                titleExact,
                titleInitials,
                author,
                publisher,
                thumbnailUrl,
                hashtags,
                List.of()
        );
    }
}
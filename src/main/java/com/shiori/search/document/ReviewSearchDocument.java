package com.shiori.search.document;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.elasticsearch.annotations.Document;
import org.springframework.data.elasticsearch.annotations.Field;
import org.springframework.data.elasticsearch.annotations.FieldType;

import java.time.OffsetDateTime;
import java.util.List;

@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor
@Document(indexName = "shiori-reviews")
public class ReviewSearchDocument {

    @Id
    private Long id;

    @Field(type = FieldType.Text, analyzer = "nori", searchAnalyzer = "nori")
    private String title;

    @Field(type = FieldType.Keyword)
    private String titleExact;

    @Field(type = FieldType.Keyword)
    private String titleInitials;

    private Long bookId;

    @Field(type = FieldType.Text, analyzer = "nori", searchAnalyzer = "nori")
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

    // PR #28의 리뷰 제목 중간 포함 검색에 사용한다.
    @Field(type = FieldType.Keyword)
    private List<String> searchSuffixes;

    @Field(type = FieldType.Long)
    private Long genreId;

    @Field(type = FieldType.Long)
    private List<Long> emotionIds;

    @Field(type = FieldType.Date, pattern = "uuuu-MM-dd'T'HH:mm:ssXXX")
    private OffsetDateTime publishedAt;

    @Field(type = FieldType.Integer)
    private Integer likeCount;

    @Field(type = FieldType.Integer)
    private Integer viewCount;

    public ReviewSearchDocument(
            Long id,
            String title,
            String titleExact,
            String titleInitials,
            Long bookId,
            String bookTitle,
            String bookTitleExact,
            String bookTitleInitials,
            String bookAuthor,
            String bookPublisher,
            String bookThumbnailUrl,
            String nickname,
            String nicknameExact,
            String content,
            String thumbnailUrl,
            List<String> hashtags,
            List<String> searchSuffixes
    ) {
        this(
                id,
                title,
                titleExact,
                titleInitials,
                bookId,
                bookTitle,
                bookTitleExact,
                bookTitleInitials,
                bookAuthor,
                bookPublisher,
                bookThumbnailUrl,
                nickname,
                nicknameExact,
                content,
                thumbnailUrl,
                hashtags,
                searchSuffixes,
                null,
                List.of(),
                null,
                0,
                0
        );
    }
}
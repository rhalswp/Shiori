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

    @Field(type = FieldType.Text, analyzer = "nori", searchAnalyzer = "nori")
    private String title;

    @Field(type = FieldType.Keyword)
    private String titleExact;

    @Field(type = FieldType.Keyword)
    private String titleInitials;

    @Field(type = FieldType.Text, analyzer = "nori", searchAnalyzer = "nori")
    private String author;

    private String publisher;
    private String thumbnailUrl;
    private List<String> hashtags;

    @Field(type = FieldType.Keyword)
    private List<String> searchSuffixes;
}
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
@Document(indexName = "shiori-users")
public class UserSearchDocument {

    @Id
    private Long id;

    @Field(type = FieldType.Text, analyzer = "nori", searchAnalyzer = "nori")
    private String nickname;

    @Field(type = FieldType.Keyword)
    private String nicknameExact;

    @Field(type = FieldType.Keyword)
    private String nicknameInitials;

    private String profileImageUrl;

    @Field(type = FieldType.Keyword)
    private List<String> searchSuffixes;
}
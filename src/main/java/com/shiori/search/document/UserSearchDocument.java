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

    // PR #28의 닉네임 중간 포함 검색에 사용한다.
    @Field(type = FieldType.Keyword)
    private List<String> searchSuffixes;

    @Field(type = FieldType.Integer)
    private Integer followerCount;

    @Field(type = FieldType.Integer)
    private Integer reviewViewCount;

    public UserSearchDocument(
            Long id,
            String nickname,
            String nicknameExact,
            String nicknameInitials,
            String profileImageUrl,
            List<String> searchSuffixes
    ) {
        this(
                id,
                nickname,
                nicknameExact,
                nicknameInitials,
                profileImageUrl,
                searchSuffixes,
                0,
                0
        );
    }
}
package com.shiori.user.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.OffsetDateTime;
import java.util.Objects;

@Getter
@Entity
@Table(name = "ai_reports")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class AiReport {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "report_data", nullable = false, columnDefinition = "jsonb")
    private String reportData;

    @Column(name = "ai_comment", columnDefinition = "text")
    private String aiComment;

    @Column(name = "generated_at", nullable = false, updatable = false)
    private OffsetDateTime generatedAt;

    public static AiReport create(User user, String reportData, OffsetDateTime generatedAt) {
        AiReport report = new AiReport();
        report.user = Objects.requireNonNull(user);
        report.reportData = Objects.requireNonNull(reportData);
        report.generatedAt = Objects.requireNonNull(generatedAt);
        return report;
    }

    // 요약 보충은 통계 생성 시각을 바꾸지 않아 캐시 수명을 연장하지 않음
    public void completeComment(String comment) {
        if (comment == null || comment.isBlank()) {
            throw new IllegalArgumentException("리포트 해석이 필요합니다.");
        }
        if (aiComment != null) {
            throw new IllegalStateException("이미 해석이 저장된 리포트입니다.");
        }
        aiComment = comment;
    }
}

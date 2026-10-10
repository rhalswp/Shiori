package com.shiori.user.entity;

import org.junit.jupiter.api.Test;

import static com.shiori.user.support.UserReportFixtures.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AiReportTest {

    @Test
    void preservesStatisticsAndDatesWhenAddingComment() {
        var user = User.createLocal("reader@example.test", "hash", "reader", (short) 2000, Gender.NONE, 1);
        var entity = AiReport.create(user, "{\"version\":1}", NOW);
        entity.completeComment("통계 기반 해석");
        assertThat(entity.getReportData()).isEqualTo("{\"version\":1}");
        assertThat(entity.getGeneratedAt()).isEqualTo(NOW);
        assertThat(entity.getAiComment()).isEqualTo("통계 기반 해석");
        assertThrows(IllegalStateException.class, () -> entity.completeComment("다른 해석"));
    }

    @Test
    void rejectsBlankComment() {
        var user = User.createLocal("reader@example.test", "hash", "reader", (short) 2000, Gender.NONE, 1);
        var entity = AiReport.create(user, "{}", NOW);
        assertThrows(IllegalArgumentException.class, () -> entity.completeComment(" "));
    }
}

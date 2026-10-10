package com.shiori.user.repository;

import com.shiori.user.entity.AiReport;
import com.shiori.user.entity.Gender;
import com.shiori.user.entity.User;
import com.shiori.user.service.UserReportSnapshot;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import tools.jackson.databind.json.JsonMapper;

import java.util.UUID;

import static com.shiori.user.support.UserReportFixtures.*;
import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class AiReportRepositoryTest {

    @Autowired private AiReportRepository repository;
    @Autowired private TestEntityManager entityManager;

    @Test
    void storesJsonSnapshotAndSelectsNewestVersion() {
        String unique = UUID.randomUUID().toString().substring(0, 12);
        User user = entityManager.persistAndFlush(User.createLocal(unique + "@example.test", "hash",
                "r" + unique, (short) 2000, Gender.NONE, 1));
        Long userId = user.getId();
        var mapper = JsonMapper.builder().build();
        String json = mapper.writeValueAsString(snapshot());
        var first = repository.saveAndFlush(AiReport.create(user, json, NOW));
        var latest = repository.saveAndFlush(AiReport.create(user, json, NOW));
        Long latestId = latest.getId();
        assertThat(latestId).isGreaterThan(first.getId());
        latest.completeComment("통계 기반 해석");
        entityManager.flush();
        entityManager.clear();
        var restored = repository.findFirstByUserIdOrderByGeneratedAtDescIdDesc(userId).orElseThrow();
        assertThat(restored.getId()).isEqualTo(latestId);
        assertThat(restored.getAiComment()).isEqualTo("통계 기반 해석");
        var restoredSnapshot = mapper.readValue(restored.getReportData(), UserReportSnapshot.class);
        assertThat(restoredSnapshot.reviewIds()).containsExactlyElementsOf(snapshot().reviewIds());
        assertThat(restoredSnapshot.report().favoriteGenres()).isEqualTo(report().favoriteGenres());
        assertThat(restored.getGeneratedAt().toInstant()).isEqualTo(NOW.toInstant());
    }
}

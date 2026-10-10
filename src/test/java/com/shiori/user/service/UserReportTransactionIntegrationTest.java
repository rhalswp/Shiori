package com.shiori.user.service;

import com.shiori.user.repository.AiReportRepository;
import com.zaxxer.hikari.HikariDataSource;
import jakarta.persistence.EntityManager;
import org.hibernate.Session;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.util.AopTestUtils;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import javax.sql.DataSource;
import java.sql.Connection;
import java.time.Clock;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static com.shiori.user.support.UserReportFixtures.NOW;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.doAnswer;

@DataJpaTest(properties = {
        "spring.datasource.hikari.maximum-pool-size=2",
        "spring.datasource.hikari.minimum-idle=2",
        "spring.datasource.hikari.connection-timeout=1000"
})
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Transactional(propagation = Propagation.NOT_SUPPORTED)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@Import({UserReportStorageService.class, UserReportStatsService.class,
        UserReportQueryService.class, UserReportTransactionIntegrationTest.Config.class})
class UserReportTransactionIntegrationTest {

    @Autowired private UserReportQueryService queryService;
    @Autowired private UserReportStorageService storageService;
    @Autowired private AiReportRepository reportRepository;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private EntityManager entityManager;
    @Autowired private DataSource dataSource;
    @Autowired private RollbackProbe rollbackProbe;
    @MockitoBean private UserReportSummaryAsyncService asyncService;
    @MockitoSpyBean private UserReportStatsService statsService;
    private UserReportStatsService statsTarget;

    private final List<Long> users = new ArrayList<>();
    private final List<Long> books = new ArrayList<>();

    @BeforeEach
    void setUp() {
        // 설정 단계에서는 트랜잭션 프록시를 호출하지 않고 내부 Spy에만 답변을 등록
        statsTarget = AopTestUtils.getUltimateTargetObject(statsService);
        Long genre = jdbc.queryForObject("SELECT id FROM genres ORDER BY id LIMIT 1", Long.class);
        for (int index = 0; index < 5; index++) {
            books.add(jdbc.queryForObject(
                    "INSERT INTO books(isbn,title,genre_id) VALUES (?,'리포트 동시성 테스트',?) RETURNING id",
                    Long.class, "tx-" + UUID.randomUUID().toString().substring(0, 12), genre));
        }
    }

    @AfterEach
    void tearDown() {
        // 기본 롤백 밖에서 만든 테스트 소유 행만 제거하고 다른 데이터는 유지
        for (Long user : users) {
            jdbc.update("DELETE FROM reviews WHERE user_id = ?", user);
            jdbc.update("DELETE FROM users WHERE id = ?", user);
        }
        for (Long book : books) {
            jdbc.update("DELETE FROM books WHERE id = ?", book);
        }
    }

    @Test
    void completesConcurrentGenerationWhenOuterRequestsOccupyAllPoolConnections() throws Exception {
        Long firstUser = createUserWithReviews();
        Long secondUser = createUserWithReviews();
        CyclicBarrier allConnectionsHeld = new CyclicBarrier(2);
        AtomicInteger arrivals = new AtomicInteger();
        doAnswer(invocation -> {
            assertSerializableTransaction();
            if (arrivals.incrementAndGet() <= 2) {
                allConnectionsHeld.await(5, TimeUnit.SECONDS);
                assertThat(pool().getHikariPoolMXBean().getActiveConnections()).isEqualTo(2);
            }
            return invocation.callRealMethod();
        }).when(statsTarget).createSnapshot(anyLong(), any());

        try (var executor = Executors.newFixedThreadPool(2)) {
            var first = executor.submit(() -> queryService.findReport(firstUser));
            var second = executor.submit(() -> queryService.findReport(secondUser));
            assertThat(first.get(10, TimeUnit.SECONDS)).isPresent();
            assertThat(second.get(10, TimeUnit.SECONDS)).isPresent();
        }
        assertThat(reportCount(firstUser)).isEqualTo(1);
        assertThat(reportCount(secondUser)).isEqualTo(1);
    }

    @Test
    void sameUserConcurrentRequestsStoreOnlyOneSnapshot() throws Exception {
        Long user = createUserWithReviews();
        CountDownLatch firstReachedStats = new CountDownLatch(1);
        AtomicInteger arrivals = new AtomicInteger();
        doAnswer(invocation -> {
            assertSerializableTransaction();
            if (arrivals.incrementAndGet() == 1) {
                firstReachedStats.countDown();
                long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
                // 두 번째 요청도 연결을 점유한 채 사용자 잠금을 기다리게 해 경합을 재현
                while (pool().getHikariPoolMXBean().getActiveConnections() < 2
                        && System.nanoTime() < deadline) {
                    Thread.sleep(5);
                }
                assertThat(pool().getHikariPoolMXBean().getActiveConnections()).isEqualTo(2);
            }
            return invocation.callRealMethod();
        }).when(statsTarget).createSnapshot(anyLong(), any());

        try (var executor = Executors.newFixedThreadPool(2)) {
            var first = executor.submit(() -> queryService.findReport(user));
            assertThat(firstReachedStats.await(5, TimeUnit.SECONDS)).isTrue();
            var second = executor.submit(() -> queryService.findReport(user));
            assertThat(first.get(10, TimeUnit.SECONDS)).isPresent();
            assertThat(second.get(10, TimeUnit.SECONDS)).isPresent();
        }
        assertThat(reportCount(user)).isEqualTo(1);
    }

    @Test
    void rollsBackSavedSnapshotWithOuterTransaction() {
        Long user = createUserWithReviews();
        doAnswer(invocation -> {
            assertSerializableTransaction();
            return invocation.callRealMethod();
        }).when(statsTarget).createSnapshot(anyLong(), any());
        assertThrows(IllegalStateException.class, () -> rollbackProbe.createThenFail(user));
        assertThat(reportCount(user)).isZero();
        assertThat(reportRepository.findFirstByUserIdOrderByGeneratedAtDescIdDesc(user)).isEmpty();
    }

    private void assertSerializableTransaction() {
        assertThat(TransactionSynchronizationManager.isActualTransactionActive()).isTrue();
        entityManager.unwrap(Session.class).doWork(connection ->
                assertThat(connection.getTransactionIsolation()).isEqualTo(Connection.TRANSACTION_SERIALIZABLE));
    }

    private HikariDataSource pool() {
        assertThat(dataSource).isInstanceOf(HikariDataSource.class);
        return (HikariDataSource) dataSource;
    }

    private long reportCount(Long user) {
        return jdbc.queryForObject("SELECT count(*) FROM ai_reports WHERE user_id = ?", Long.class, user);
    }

    private Long createUserWithReviews() {
        String unique = UUID.randomUUID().toString().substring(0, 12);
        Long user = jdbc.queryForObject("""
                INSERT INTO users(email,password,nickname,birth_year,gender)
                VALUES (?,'hash',?,2000,'NONE') RETURNING id
                """, Long.class, unique + "@example.test", "tx" + unique);
        users.add(user);
        for (Long book : books) {
            jdbc.update("""
                    INSERT INTO reviews(user_id,book_id,title,content,rating,status,published_at)
                    VALUES (?,?,'제목','본문',8,'PUBLISHED',?::timestamptz)
                    """, user, book, NOW.minusDays(1).toString());
        }
        return user;
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class Config {

        @Bean
        Clock reportTestClock() {
            return Clock.fixed(NOW.toInstant(), ZoneOffset.UTC);
        }

        @Bean
        ObjectMapper reportTestMapper() {
            return JsonMapper.builder().build();
        }

        @Bean
        RollbackProbe rollbackProbe(UserReportStorageService service) {
            return new RollbackProbe(service);
        }
    }

    static class RollbackProbe {

        private final UserReportStorageService service;

        RollbackProbe(UserReportStorageService service) {
            this.service = service;
        }

        @Transactional(isolation = Isolation.SERIALIZABLE)
        public void createThenFail(Long user) {
            assertThat(service.findOrRefresh(user)).isPresent();
            throw new IllegalStateException("저장 직후 실패 재현");
        }
    }
}

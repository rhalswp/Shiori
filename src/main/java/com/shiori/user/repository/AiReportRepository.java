package com.shiori.user.repository;

import com.shiori.user.entity.AiReport;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface AiReportRepository extends JpaRepository<AiReport, Long> {

    Optional<AiReport> findFirstByUserIdOrderByGeneratedAtDescIdDesc(Long userId);
}

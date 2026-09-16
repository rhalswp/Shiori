package com.shiori.emotion.repository;

import com.shiori.emotion.entity.Emotion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface EmotionRepository extends JpaRepository<Emotion, Long> {

    List<Emotion> findAllByOrderByDisplayOrderAsc();
}
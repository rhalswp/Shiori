package com.shiori.main.service;

import com.shiori.sentence.dto.response.SentenceResponse;
import com.shiori.sentence.dto.response.SentencesResponse;
import com.shiori.sentence.repository.SentenceRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MainSentenceService {

    private final SentenceRepository sentenceRepository;

    public SentencesResponse getSentences() {
        return new SentencesResponse(
                sentenceRepository.findRandomSentences().stream()
                        .map(SentenceResponse::from)
                        .toList()
        );
    }
}
package com.shiori.meta.controller;

import com.shiori.meta.dto.response.EmotionListResponse;
import com.shiori.meta.dto.response.EmotionResponse;
import com.shiori.meta.dto.response.GenreListResponse;
import com.shiori.meta.dto.response.GenreResponse;
import com.shiori.meta.service.MetaService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.hamcrest.Matchers.nullValue;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(MetaController.class)
@AutoConfigureMockMvc(addFilters = false)
class MetaControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private MetaService metaService;

    @Test
    void returnsGenres() throws Exception {
        when(metaService.getGenres()).thenReturn(
                new GenreListResponse(
                        List.of(
                                new GenreResponse(
                                        9L,
                                        "문학",
                                        9
                                )
                        )
                )
        );

        mockMvc.perform(get("/api/v1/meta/genres"))
                .andExpect(status().isOk())
                .andExpect(
                        jsonPath("$.success")
                                .value(true)
                )
                .andExpect(
                        jsonPath("$.data.genres[0].id")
                                .value(9)
                )
                .andExpect(
                        jsonPath("$.data.genres[0].name")
                                .value("문학")
                )
                .andExpect(
                        jsonPath(
                                "$.data.genres[0].displayOrder"
                        ).value(9)
                )
                .andExpect(
                        jsonPath("$.error")
                                .value(nullValue())
                )
                .andExpect(
                        jsonPath("$.timestamp")
                                .exists()
                );
    }

    @Test
    void returnsEmotions() throws Exception {
        when(metaService.getEmotions()).thenReturn(
                new EmotionListResponse(
                        List.of(
                                new EmotionResponse(
                                        1L,
                                        "위로",
                                        1
                                )
                        )
                )
        );

        mockMvc.perform(get("/api/v1/meta/emotions"))
                .andExpect(status().isOk())
                .andExpect(
                        jsonPath("$.success")
                                .value(true)
                )
                .andExpect(
                        jsonPath("$.data.emotions[0].id")
                                .value(1)
                )
                .andExpect(
                        jsonPath("$.data.emotions[0].name")
                                .value("위로")
                )
                .andExpect(
                        jsonPath(
                                "$.data.emotions[0].displayOrder"
                        ).value(1)
                )
                .andExpect(
                        jsonPath("$.error")
                                .value(nullValue())
                );
    }
}
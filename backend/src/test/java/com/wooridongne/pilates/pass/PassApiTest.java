package com.wooridongne.pilates.pass;

import java.time.Clock;
import java.time.LocalDate;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class PassApiTest {
    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired Clock clock;

    // 회원 번호, 남은 횟수, 만료일까지의 일수, 만료 여부 순서로 확인한다.
    @ParameterizedTest
    @CsvSource({
        "HJ001, 7, 30, false",
        "HJ002, 1, 30, false",
        "HJ003, 0, 30, false",
        "HJ004, 3, -1, true",
        "HJ005, 10, 30, false",
        "HJ006, 10, 30, false",
        "HJ007, 10, 30, false"
    })
    void showsPassForRequestedMember(String id, int remaining, int days, boolean expired) throws Exception {
        LocalDate expiry = LocalDate.now(clock).plusDays(days);

        mvc.perform(get("/api/pass").header("X-Member-Id", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.remainingCount").value(remaining))
                .andExpect(jsonPath("$.expiresOn").value(expiry.toString()))
                .andExpect(jsonPath("$.expired").value(expired));
    }

    @Test
    void validThroughExpiryDateInKorea() throws Exception {
        jdbc.update("UPDATE passes SET expires_on = ? WHERE member_id = 'HJ001'",
                LocalDate.now(clock));

        mvc.perform(get("/api/pass").header("X-Member-Id", "HJ001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.expired").value(false));
    }

    @Test
    void missingMemberId() throws Exception {
        mvc.perform(get("/api/pass"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("MEMBER_ID_REQUIRED"))
                .andExpect(jsonPath("$.message").value("회원 번호를 입력해 주세요."));
    }

    @Test
    void blankMemberId() throws Exception {
        mvc.perform(get("/api/pass").header("X-Member-Id", "  "))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("MEMBER_ID_REQUIRED"));
    }

    @Test
    void unknownMember() throws Exception {
        mvc.perform(get("/api/pass").header("X-Member-Id", "HJ999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("MEMBER_NOT_FOUND"))
                .andExpect(jsonPath("$.message").value("등록된 회원을 찾을 수 없습니다."));
    }

    @Test
    void memberWithoutPass() throws Exception {
        jdbc.update("INSERT INTO members (member_id) VALUES ('HJ008')");

        mvc.perform(get("/api/pass").header("X-Member-Id", "HJ008"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("PASS_NOT_FOUND"))
                .andExpect(jsonPath("$.message").value("이용권을 찾을 수 없습니다."));
    }
}

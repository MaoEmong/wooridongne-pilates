package com.wooridongne.pilates.reservation;

import java.time.LocalDate;

import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ReservationApiTest {
    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired EntityManager entityManager;

    private MockHttpServletRequestBuilder reserve(String memberId, long classId) {
        return post("/api/reservations").header("X-Member-Id", memberId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"classId\":" + classId + "}");
    }

    private LocalDate classDate() {
        return jdbc.queryForObject("SELECT CAST(starts_at AS DATE) FROM classes WHERE class_id = 2",
                LocalDate.class);
    }

    @Test
    void reservesOneSeatWithoutDeductingPass() throws Exception {
        var result = mvc.perform(reserve("HJ001", 2))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.classId").value(2))
                .andReturn();
        Long id = jdbc.queryForObject("""
                SELECT reservation_id FROM reservations
                WHERE member_id = 'HJ001' AND class_id = 2 AND attended_at IS NULL
                """, Long.class);
        jsonPath("$.reservationId").value(id).match(result);

        // 실제 앱에서 다시 조회할 때처럼 저장된 값을 새로 읽는다.
        entityManager.clear();
        mvc.perform(get("/api/pass").header("X-Member-Id", "HJ001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.remainingCount").value(7));
        mvc.perform(get("/api/classes").header("X-Member-Id", "HJ001").param("date", classDate().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.classId == 2)].remainingSeats").value(contains(5)))
                .andExpect(jsonPath("$[?(@.classId == 2)].reserved").value(contains(true)));
    }

    @Test
    void cannotBookTwoClassesWithOneUseLeft() throws Exception {
        mvc.perform(reserve("HJ002", 2)).andExpect(status().isCreated());
        mvc.perform(reserve("HJ002", 4))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("NO_AVAILABLE_USES"));
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM reservations WHERE member_id = 'HJ002'",
                Integer.class)).isOne();
    }

    @Test
    void attendedClassesDoNotCountAgainstRemainingUsesAgain() throws Exception {
        // 남은 2회 중 출석 전 예약은 1건이므로 한 번 더 예약할 수 있다.
        jdbc.update("UPDATE passes SET remaining_count = 2 WHERE member_id = 'HJ001'");
        jdbc.update("UPDATE reservations SET attended_at = LOCALTIMESTAMP WHERE reservation_id = 1");
        mvc.perform(reserve("HJ001", 2)).andExpect(status().isCreated());
    }

    @Test
    void acceptsClassOnExpiryDate() throws Exception {
        jdbc.update("UPDATE passes SET expires_on = ? WHERE member_id = 'HJ002'", classDate());
        mvc.perform(reserve("HJ002", 2)).andExpect(status().isCreated());
    }

    @Test
    void rejectsClassAfterExpiryEvenIfPassIsValidToday() throws Exception {
        jdbc.update("UPDATE passes SET expires_on = CURRENT_DATE WHERE member_id = 'HJ002'");
        jdbc.update("UPDATE classes SET starts_at = CURRENT_DATE + 1 WHERE class_id = 2");
        mvc.perform(reserve("HJ002", 2))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CLASS_AFTER_EXPIRY"));
    }

    @ParameterizedTest
    @CsvSource({
            "HJ001, 5, ALREADY_RESERVED",
            "HJ005, 3, ALREADY_RESERVED",
            "HJ001, 3, CLASS_FULL",
            "HJ003, 2, NO_AVAILABLE_USES",
            "HJ004, 2, PASS_EXPIRED"
    })
    void rejectsUnavailableReservation(String memberId, long classId, String code) throws Exception {
        mvc.perform(reserve(memberId, classId))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(code))
                .andExpect(jsonPath("$.message").isNotEmpty());
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM reservations", Integer.class)).isEqualTo(5);
    }

    @Test
    void requiresMemberId() throws Exception {
        mvc.perform(post("/api/reservations").contentType(MediaType.APPLICATION_JSON).content("{\"classId\":2}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("MEMBER_ID_REQUIRED"));
    }

    @ParameterizedTest
    @CsvSource({"HJ999, 2, MEMBER_NOT_FOUND", "HJ001, 999, CLASS_NOT_FOUND", "HJ008, 2, PASS_NOT_FOUND"})
    void rejectsMissingMemberClassOrPass(String memberId, long classId, String code) throws Exception {
        jdbc.update("INSERT INTO members (member_id) VALUES ('HJ008')");
        mvc.perform(reserve(memberId, classId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value(code));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "{", "{}", "{\"classId\":null}", "{\"classId\":0}",
            "{\"classId\":-1}", "{\"classId\":2.5}", "{\"classId\":\"abc\"}"})
    void requiresPositiveIntegerClassId(String body) throws Exception {
        mvc.perform(post("/api/reservations").header("X-Member-Id", "HJ001")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
    }
}

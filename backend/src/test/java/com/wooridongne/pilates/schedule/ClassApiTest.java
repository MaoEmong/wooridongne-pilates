package com.wooridongne.pilates.schedule;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ClassApiTest {
    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    private LocalDate day;

    @BeforeEach
    void setUp() {
        day = jdbc.queryForObject("SELECT CAST(starts_at AS DATE) FROM classes WHERE class_id = 2",
                LocalDate.class);
        // 밤늦게 테스트해도 '2시간 뒤' 수업이 다음 날 수업에 섞이지 않도록 한다.
        jdbc.update("UPDATE classes SET starts_at = ? WHERE class_id = 1", day.atStartOfDay().minusSeconds(1));
    }

    private MockHttpServletRequestBuilder schedule(String memberId) {
        return get("/api/classes").header("X-Member-Id", memberId).param("date", day.toString());
    }

    @Test
    void returnsScheduleInTimeOrderWithRemainingSeats() throws Exception {
        mvc.perform(schedule("HJ001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(4))
                .andExpect(jsonPath("$[0].classId").value(2))
                .andExpect(jsonPath("$[0].startsAt").value(day + "T09:00:00+09:00"))
                .andExpect(jsonPath("$[0].instructor").value("한서윤"))
                .andExpect(jsonPath("$[0].capacity").value(6))
                .andExpect(jsonPath("$[0].remainingSeats").value(6))
                .andExpect(jsonPath("$[0].reserved").value(false))
                .andExpect(jsonPath("$[1].remainingSeats").value(0))
                .andExpect(jsonPath("$[1].reserved").value(false))
                .andExpect(jsonPath("$[2].remainingSeats").value(1))
                .andExpect(jsonPath("$[3].remainingSeats").value(5))
                .andExpect(jsonPath("$[3].reserved").value(true));
    }

    @Test
    void sameSeatsButDifferentReservationsForAnotherMember() throws Exception {
        mvc.perform(schedule("HJ005"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[1].remainingSeats").value(0))
                .andExpect(jsonPath("$[1].reserved").value(true))
                .andExpect(jsonPath("$[3].remainingSeats").value(5))
                .andExpect(jsonPath("$[3].reserved").value(false));
    }

    @Test
    void includesMidnightAndExcludesNextMidnight() throws Exception {
        jdbc.update("UPDATE classes SET starts_at = ? WHERE class_id = 5", day.atStartOfDay());
        jdbc.update("UPDATE classes SET starts_at = ? WHERE class_id = 4", day.plusDays(1).atStartOfDay());

        mvc.perform(schedule("HJ001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[0].classId").value(5))
                .andExpect(jsonPath("$[1].classId").value(2))
                .andExpect(jsonPath("$[2].classId").value(3));
    }

    @Test
    void attendedSeatIsNotVacant() throws Exception {
        jdbc.update("UPDATE reservations SET attended_at = CURRENT_TIMESTAMP WHERE reservation_id = 5");

        mvc.perform(schedule("HJ001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[3].remainingSeats").value(5));
    }

    // day는 서버를 시작한 다음 날이다. 그 주의 월요일을 기준으로 하면 일요일 실행 때 한 주가 밀린다.
    private LocalDate nextWeekSunday() {
        return day.minusDays(1).with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY)).plusWeeks(1);
    }

    @Test
    void returnsFourDailyClassesFromDayAfterTomorrowThroughNextSunday() throws Exception {
        for (LocalDate date = day.plusDays(1); !date.isAfter(nextWeekSunday()); date = date.plusDays(1)) {
            mvc.perform(get("/api/classes").header("X-Member-Id", "HJ001")
                            .param("date", date.toString()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.length()").value(4))
                    .andExpect(jsonPath("$[0].startsAt").value(date + "T09:00:00+09:00"))
                    .andExpect(jsonPath("$[1].startsAt").value(date + "T11:00:00+09:00"))
                    .andExpect(jsonPath("$[2].startsAt").value(date + "T15:00:00+09:00"))
                    .andExpect(jsonPath("$[3].startsAt").value(date + "T19:00:00+09:00"));
        }
    }

    @Test
    void returnsEmptyListOnMondayAfterNextWeek() throws Exception {
        mvc.perform(get("/api/classes").header("X-Member-Id", "HJ001")
                        .param("date", nextWeekSunday().plusDays(1).toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void dateIsRequired() throws Exception {
        mvc.perform(get("/api/classes").header("X-Member-Id", "HJ001"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "2026-02-30", "20261222", "tomorrow"})
    void invalidDate(String input) throws Exception {
        mvc.perform(get("/api/classes").header("X-Member-Id", "HJ001").param("date", input))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"))
                .andExpect(jsonPath("$.message").value("요청한 날짜 또는 번호를 확인해 주세요."));
    }

    @Test
    void memberIdIsRequired() throws Exception {
        mvc.perform(get("/api/classes").param("date", day.toString()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("MEMBER_ID_REQUIRED"));
    }

    @Test
    void unknownMember() throws Exception {
        mvc.perform(schedule("HJ999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("MEMBER_NOT_FOUND"));
    }
}

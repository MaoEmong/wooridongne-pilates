package com.wooridongne.pilates.reservation;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZonedDateTime;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ReservationListApiTest {
    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired ReservationRepository reservations;
    @Autowired Clock clock;

    private MockHttpServletRequestBuilder myReservations(String memberId) {
        return get("/api/reservations").header("X-Member-Id", memberId);
    }

    @Test
    void showsLessonAndCancellationDetailsInKoreanTime() throws Exception {
        LocalDate tomorrow = LocalDate.now(clock).plusDays(1);
        mvc.perform(myReservations("HJ001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].reservationId").value(1))
                .andExpect(jsonPath("$[0].classId").value(1))
                .andExpect(jsonPath("$[0].cancellable").value(false))
                .andExpect(jsonPath("$[1].reservationId").value(5))
                .andExpect(jsonPath("$[1].classId").value(5))
                .andExpect(jsonPath("$[1].instructor").value("박지민"))
                .andExpect(jsonPath("$[1].startsAt").value(tomorrow + "T19:00:00+09:00"))
                .andExpect(jsonPath("$[1].cancelUntil").value(tomorrow + "T16:00:00+09:00"))
                .andExpect(jsonPath("$[1].cancellable").value(true));
    }

    @Test
    void showsOnlyOwnReservationEvenWhenSharingAClass() throws Exception {
        // HJ005와 HJ006은 같은 3번 수업을 예약했다.
        mvc.perform(myReservations("HJ006"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].reservationId").value(3))
                .andExpect(jsonPath("$[0].classId").value(3));
    }

    @Test
    void newReservationAppearsInStartTimeOrder() throws Exception {
        mvc.perform(post("/api/reservations").header("X-Member-Id", "HJ001")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"classId\":2}"))
                .andExpect(status().isCreated());

        // 마지막에 예약한 오전 9시 수업을 기존 오후 7시 수업보다 앞에 보여준다.
        mvc.perform(myReservations("HJ001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[0].classId").value(1))
                .andExpect(jsonPath("$[1].classId").value(2))
                .andExpect(jsonPath("$[2].classId").value(5));
    }

    @Test
    void excludesAttendedReservations() throws Exception {
        jdbc.update("UPDATE reservations SET attended_at = LOCALTIMESTAMP WHERE reservation_id = 1");
        mvc.perform(myReservations("HJ001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].reservationId").value(5));
    }

    @Test
    void returnsEmptyArrayWhenNoReservationsExist() throws Exception {
        mvc.perform(myReservations("HJ002"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void cancellationDeadlineCanFallOnPreviousDay() throws Exception {
        LocalDate tomorrow = LocalDate.now(clock).plusDays(1);
        jdbc.update("UPDATE classes SET starts_at = ? WHERE class_id = 4", tomorrow.atTime(1, 0));
        mvc.perform(myReservations("HJ007"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].cancelUntil").value(tomorrow.minusDays(1) + "T22:00:00+09:00"));
    }

    // 실제 시계가 흐르는 동안에도 마감 직전, 정각, 직후를 정확하게 비교한다.
    @ParameterizedTest
    @CsvSource({"15:59:59, true", "16:00:00, true", "16:00:01, false"})
    void includesExactThreeHourDeadline(LocalTime time, boolean expected) {
        jdbc.update("UPDATE classes SET starts_at = TIMESTAMP '2026-12-22 19:00:00' WHERE class_id = 4");
        Reservation reservation = reservations.findPendingByMemberId("HJ007").getFirst();
        ZonedDateTime now = ZonedDateTime.of(LocalDate.of(2026, 12, 22), time, clock.getZone());

        assertThat(ReservationListItem.from(reservation, now).cancellable()).isEqualTo(expected);
    }

    @Test
    void requiresMemberId() throws Exception {
        mvc.perform(get("/api/reservations"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("MEMBER_ID_REQUIRED"));
    }

    @Test
    void rejectsBlankMemberId() throws Exception {
        mvc.perform(myReservations("  "))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("MEMBER_ID_REQUIRED"));
    }

    @Test
    void rejectsUnknownMember() throws Exception {
        mvc.perform(myReservations("HJ999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("MEMBER_NOT_FOUND"));
    }
}

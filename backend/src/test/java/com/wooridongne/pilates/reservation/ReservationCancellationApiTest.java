package com.wooridongne.pilates.reservation;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;

import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// 취소 시각을 바꾸는 테스트에는 다른 테스트와 분리된 예시 데이터를 사용한다.
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:cancellation;DB_CLOSE_ON_EXIT=FALSE;TIME ZONE=Asia/Seoul")
@AutoConfigureMockMvc
@Transactional
class ReservationCancellationApiTest {
    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired EntityManager entityManager;
    @MockitoBean Clock clock;

    private LocalDate classDate;

    @BeforeEach
    void setUp() {
        // 5번 예약은 HJ001 회원의 19시 수업이다.
        classDate = jdbc.queryForObject("SELECT CAST(starts_at AS DATE) FROM classes WHERE class_id = 5",
                LocalDate.class);
        when(clock.getZone()).thenReturn(ZoneId.of("Asia/Seoul"));
        setTime("16:00:00");
    }

    private void setTime(String time) {
        var instant = classDate.atTime(LocalTime.parse(time)).atZone(clock.getZone()).toInstant();
        when(clock.instant()).thenReturn(instant);
    }

    private MockHttpServletRequestBuilder cancel(String memberId, String id) {
        return delete("/api/reservations/{id}", id).header("X-Member-Id", memberId);
    }

    // 실제로 저장한 뒤 다시 조회해 빈자리와 이용권까지 확인한다.
    private void checkState(boolean cancelled) throws Exception {
        entityManager.flush();
        entityManager.clear();
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM reservations WHERE reservation_id = 5",
                Integer.class)).isEqualTo(cancelled ? 0 : 1);
        mvc.perform(get("/api/classes").header("X-Member-Id", "HJ001").param("date", classDate.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.classId == 5)].remainingSeats").value(contains(cancelled ? 6 : 5)))
                .andExpect(jsonPath("$[?(@.classId == 5)].reserved").value(contains(!cancelled)));
        mvc.perform(get("/api/pass").header("X-Member-Id", "HJ001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.remainingCount").value(7));
    }

    @ParameterizedTest
    @ValueSource(strings = {"15:59:59", "16:00:00"})
    void acceptsCancellationThroughExactThreeHourDeadline(String time) throws Exception {
        setTime(time);
        MvcResult result = mvc.perform(cancel("HJ001", "5"))
                .andExpect(status().isNoContent())
                .andExpect(content().string("")).andReturn();
        checkState(true);
        printCancellationResult(time, result);
        mvc.perform(get("/api/reservations").header("X-Member-Id", "HJ001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].reservationId").value(1));
    }

    // 과제 필수 테스트. 마감이 지나면 취소를 거절하고 기존 예약과 자리를 유지한다.
    @ParameterizedTest
    @ValueSource(strings = {"16:00:01", "16:01:00", "18:59:59"})
    void rejectsCancellationWithinThreeHoursAndKeepsReservation(String time) throws Exception {
        setTime(time);
        MvcResult result = mvc.perform(cancel("HJ001", "5"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CANCELLATION_CLOSED"))
                .andExpect(jsonPath("$.message").value("수업 시작 3시간 전까지만 취소할 수 있습니다.")).andReturn();
        checkState(false);
        printCancellationResult(time, result);
    }

    // 테스트 보고서에 요청 시각과 응답, 실제 남은 예약 건수를 함께 남긴다.
    private void printCancellationResult(String time, MvcResult result) {
        Integer rows = jdbc.queryForObject("SELECT COUNT(*) FROM reservations WHERE reservation_id = 5", Integer.class);
        System.out.printf("CANCEL id=5 class=19:00:00 request=%s status=%d reservationRows=%d%n",
                time, result.getResponse().getStatus(), rows);
    }

    @Test
    void rechecksDeadlineEvenIfListShowedCancellationWasPossible() throws Exception {
        mvc.perform(get("/api/reservations").header("X-Member-Id", "HJ001"))
                .andExpect(jsonPath("$[?(@.reservationId == 5)].cancellable").value(contains(true)));
        setTime("16:00:01");
        mvc.perform(cancel("HJ001", "5"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CANCELLATION_CLOSED"));
        checkState(false);
    }

    @Test
    void cannotCancelAnotherMembersReservation() throws Exception {
        mvc.perform(cancel("HJ002", "5"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("RESERVATION_NOT_FOUND"));
        checkState(false);
    }

    @Test
    void cannotCancelAnAttendedReservation() throws Exception {
        jdbc.update("UPDATE reservations SET attended_at = ? WHERE reservation_id = 5", classDate.atTime(19, 0));
        setTime("19:01:00");
        mvc.perform(cancel("HJ001", "5"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ALREADY_ATTENDED"));
        checkState(false);
    }

    @Test
    void repeatedCancellationDoesNotReleaseAnotherSeat() throws Exception {
        mvc.perform(cancel("HJ001", "5")).andExpect(status().isNoContent());
        mvc.perform(cancel("HJ001", "5"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("RESERVATION_NOT_FOUND"));
        checkState(true);
    }

    @Test
    void canBookAgainAfterCancelling() throws Exception {
        mvc.perform(cancel("HJ001", "5")).andExpect(status().isNoContent());
        // 실제로 요청을 두 번 보낼 때처럼 삭제를 먼저 반영하고 빈자리를 확인한다.
        checkState(true);
        mvc.perform(post("/api/reservations").header("X-Member-Id", "HJ001")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"classId\":5}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.classId").value(5));
    }

    @Test
    void cancellingOneMemberDoesNotRemoveAnotherBookingForSameClass() throws Exception {
        // 예약 2번과 3번은 모두 3번 수업이다. 11시 수업의 마감 직전에 취소한다.
        setTime("07:59:59");
        mvc.perform(cancel("HJ005", "2")).andExpect(status().isNoContent());
        mvc.perform(get("/api/reservations").header("X-Member-Id", "HJ005"))
                .andExpect(jsonPath("$.length()").value(0));
        mvc.perform(get("/api/reservations").header("X-Member-Id", "HJ006"))
                .andExpect(jsonPath("$[0].reservationId").value(3));
    }

    @Test
    void requiresMemberId() throws Exception {
        mvc.perform(delete("/api/reservations/5"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("MEMBER_ID_REQUIRED"));
    }

    @Test
    void rejectsUnknownMember() throws Exception {
        mvc.perform(cancel("HJ999", "5"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("MEMBER_NOT_FOUND"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "-1", "abc", "1.5"})
    void requiresPositiveIntegerReservationId(String id) throws Exception {
        mvc.perform(cancel("HJ001", id))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
    }
}

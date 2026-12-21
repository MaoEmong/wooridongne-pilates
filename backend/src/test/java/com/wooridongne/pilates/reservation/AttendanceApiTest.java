package com.wooridongne.pilates.reservation;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// 각 요청이 실제로 저장을 마치도록 테스트 전체를 한 번의 트랜잭션으로 묶지 않는다.
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:attendance;DB_CLOSE_ON_EXIT=FALSE;TIME ZONE=Asia/Seoul")
@AutoConfigureMockMvc
class AttendanceApiTest {
    private static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");
    private static final String URL = "/api/reservations/{id}/attendance";

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired ObjectMapper json;
    @MockitoBean Clock clock;

    private LocalDateTime classStart;

    @BeforeEach
    void setUp() {
        // 매번 HJ001의 이용권 7회, 미출석 예약 2건으로 시작한다.
        jdbc.update("UPDATE passes SET remaining_count = 7, expires_on = CURRENT_DATE + 30 WHERE member_id = 'HJ001'");
        jdbc.update("UPDATE reservations SET attended_at = NULL WHERE member_id = 'HJ001'");
        classStart = jdbc.queryForObject("SELECT starts_at FROM classes WHERE class_id = 1", LocalDateTime.class);
        when(clock.getZone()).thenReturn(SEOUL);
        setTime(classStart);
    }

    private void setTime(LocalDateTime time) {
        when(clock.instant()).thenReturn(time.atZone(SEOUL).toInstant());
    }

    private AttendanceResponse attend(long id) throws Exception {
        var response = mvc.perform(put(URL, id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reservationId").value(id))
                .andExpect(jsonPath("$.attendedAt").isNotEmpty())
                .andReturn().getResponse();
        return json.readValue(response.getContentAsByteArray(), AttendanceResponse.class);
    }

    private int remainingCount() {
        return jdbc.queryForObject("SELECT remaining_count FROM passes WHERE member_id = 'HJ001'", Integer.class);
    }

    private LocalDateTime storedAttendance(long id) {
        return jdbc.queryForObject("SELECT attended_at FROM reservations WHERE reservation_id = ?",
                LocalDateTime.class, id);
    }

    // 과제 필수 테스트. 시간을 5분 늦춰 재전송해도 처음 기록한 시각과 잔여 6회가 유지된다.
    @Test
    void sequentialDuplicateDeductsOnlyOnce() throws Exception {
        int before = remainingCount();
        assertThat(before).isEqualTo(7);
        AttendanceResponse first = attend(1);
        int afterFirst = remainingCount();
        assertThat(afterFirst).isEqualTo(6);
        assertThat(first.attendedAt()).isEqualTo(classStart.atZone(SEOUL).toOffsetDateTime());

        setTime(classStart.plusMinutes(5));
        AttendanceResponse retry = attend(1);
        assertThat(retry).isEqualTo(first);
        assertThat(storedAttendance(1)).isEqualTo(classStart);
        assertThat(remainingCount()).isEqualTo(6);
        System.out.printf("ATTEND sequential id=1 retry=+5min remaining=%d->%d->%d first=%s retryResult=%s%n",
                before, afterFirst, remainingCount(), first.attendedAt().atZoneSameInstant(SEOUL).toLocalDateTime(),
                retry.attendedAt().atZoneSameInstant(SEOUL).toLocalDateTime());
    }

    // 과제 필수 테스트. 두 요청을 동시에 보내고 응답과 실제 저장된 결과를 모두 비교한다.
    @Test
    void simultaneousDuplicatesDeductOnlyOnce() throws Exception {
        int before = remainingCount();
        assertThat(before).isEqualTo(7);
        var responses = attendTogether(1, 1);

        assertThat(responses.get(0)).isEqualTo(responses.get(1));
        assertThat(storedAttendance(1)).isEqualTo(classStart);
        assertThat(remainingCount()).isEqualTo(6);
        System.out.printf("ATTEND concurrent id=1 requests=%d remaining=%d->%d sameResponse=%s stored=%s%n",
                responses.size(), before, remainingCount(), responses.get(0).equals(responses.get(1)), storedAttendance(1));
    }

    @Test
    void differentReservationsOnTheSamePassEachDeductOnce() throws Exception {
        attendTogether(1, 5);
        assertThat(storedAttendance(1)).isNotNull();
        assertThat(storedAttendance(5)).isNotNull();
        assertThat(remainingCount()).isEqualTo(5);
    }

    private List<AttendanceResponse> attendTogether(long firstId, long secondId) throws Exception {
        // 두 요청이 준비될 때까지 기다렸다가 같은 시점에 출발시킨다.
        var start = new CyclicBarrier(2);
        try (var pool = Executors.newFixedThreadPool(2)) {
            var first = pool.submit(() -> {
                start.await(5, TimeUnit.SECONDS);
                return attend(firstId);
            });
            var second = pool.submit(() -> {
                start.await(5, TimeUnit.SECONDS);
                return attend(secondId);
            });
            return List.of(first.get(10, TimeUnit.SECONDS), second.get(10, TimeUnit.SECONDS));
        }
    }

    @Test
    void retryStillSucceedsAfterUsingLastCredit() throws Exception {
        jdbc.update("UPDATE passes SET remaining_count = 1 WHERE member_id = 'HJ001'");
        AttendanceResponse first = attend(1);
        assertThat(attend(1)).isEqualTo(first);
        assertThat(remainingCount()).isZero();
    }

    @Test
    void attendanceLeavesSeatOccupiedAndRemovesPendingReservation() throws Exception {
        attend(1);
        mvc.perform(get("/api/reservations").header("X-Member-Id", "HJ001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].reservationId").value(5));
        mvc.perform(get("/api/classes").header("X-Member-Id", "HJ001")
                        .param("date", classStart.toLocalDate().toString()))
                .andExpect(jsonPath("$[?(@.classId == 1)].remainingSeats").value(contains(5)));
        mvc.perform(delete("/api/reservations/1").header("X-Member-Id", "HJ001"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ALREADY_ATTENDED"));
        assertThat(remainingCount()).isEqualTo(6);
    }

    @Test
    void lateRequestUsesClassDateForExpiry() throws Exception {
        jdbc.update("UPDATE passes SET expires_on = ? WHERE member_id = 'HJ001'", classStart.toLocalDate());
        setTime(classStart.plusDays(1));
        attend(1);
        assertThat(remainingCount()).isEqualTo(6);
    }

    @Test
    void classAfterExpiryDoesNotRecordAttendance() throws Exception {
        jdbc.update("UPDATE passes SET expires_on = ? WHERE member_id = 'HJ001'",
                classStart.toLocalDate().minusDays(1));
        mvc.perform(put(URL, 1))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CLASS_AFTER_EXPIRY"));
        assertThat(storedAttendance(1)).isNull();
        assertThat(remainingCount()).isEqualTo(7);
    }

    @Test
    void noCreditDoesNotRecordAttendance() throws Exception {
        jdbc.update("UPDATE passes SET remaining_count = 0 WHERE member_id = 'HJ001'");
        mvc.perform(put(URL, 1))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("NO_AVAILABLE_USES"));
        assertThat(storedAttendance(1)).isNull();
        assertThat(remainingCount()).isZero();
    }

    @Test
    void cancelledReservationCannotBeAttended() throws Exception {
        mvc.perform(delete("/api/reservations/4").header("X-Member-Id", "HJ007"))
                .andExpect(status().isNoContent());
        mvc.perform(put(URL, 4))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("RESERVATION_NOT_FOUND"));
        mvc.perform(get("/api/pass").header("X-Member-Id", "HJ007"))
                .andExpect(jsonPath("$.remainingCount").value(10));
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "-1", "1.5", "abc"})
    void rejectsInvalidReservationId(String id) throws Exception {
        mvc.perform(put(URL, id))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
        assertThat(remainingCount()).isEqualTo(7);
    }
}

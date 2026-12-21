package com.wooridongne.pilates.reservation;

import java.util.List;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

@SpringBootTest
@AutoConfigureMockMvc
class ReservationConcurrencyTest {
    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired ObjectMapper json;

    @AfterEach
    void removeTestReservations() {
        // 두 요청이 각각 저장을 마쳐야 하므로 테스트가 추가한 예약만 직접 지운다.
        jdbc.update("DELETE FROM reservations WHERE member_id IN ('HJ002', 'HJ005') AND class_id IN (2, 4)");
    }

    @Test
    void onlyOneMemberGetsLastSeat() throws Exception {
        race("HJ002", 4, "HJ005", 4, "CLASS_FULL");
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM reservations WHERE class_id = 4",
                Integer.class)).isEqualTo(2);
    }

    @Test
    void onlyOneClassCanUseLastPassCredit() throws Exception {
        race("HJ002", 2, "HJ002", 4, "NO_AVAILABLE_USES");
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM reservations WHERE member_id = 'HJ002'",
                Integer.class)).isOne();
    }

    @Test
    void duplicateRequestsCreateOneReservation() throws Exception {
        race("HJ002", 2, "HJ002", 2, "ALREADY_RESERVED");
        assertThat(jdbc.queryForObject(
                "SELECT COUNT(*) FROM reservations WHERE member_id = 'HJ002' AND class_id = 2",
                Integer.class)).isOne();
    }

    private void race(String memberA, int classA, String memberB, int classB, String expectedError) throws Exception {
        var start = new CyclicBarrier(2);
        try (var pool = Executors.newFixedThreadPool(2)) {
            var first = pool.submit(() -> reserve(start, memberA, classA));
            var second = pool.submit(() -> reserve(start, memberB, classB));
            assertThat(List.of(first.get(10, TimeUnit.SECONDS), second.get(10, TimeUnit.SECONDS)))
                    .containsExactlyInAnyOrder("201", "409 " + expectedError);
        }
    }

    private String reserve(CyclicBarrier start, String memberId, int classId) throws Exception {
        var request = post("/api/reservations").header("X-Member-Id", memberId)
                .contentType(MediaType.APPLICATION_JSON).content("{\"classId\":" + classId + "}");
        // 두 요청이 모두 준비되면 함께 출발한다.
        start.await(5, TimeUnit.SECONDS);
        var response = mvc.perform(request).andReturn().getResponse();
        if (response.getStatus() == 201) {
            return "201";
        }
        return response.getStatus() + " " + json.readTree(response.getContentAsByteArray()).path("code").asText();
    }
}

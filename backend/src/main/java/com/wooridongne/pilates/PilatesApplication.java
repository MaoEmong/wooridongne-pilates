package com.wooridongne.pilates;

import java.time.Clock;
import java.time.ZoneId;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class PilatesApplication {
    public static void main(String[] args) {
        SpringApplication.run(PilatesApplication.class, args);
    }

    // 서버가 설치된 지역과 관계없이 수업과 이용권은 한국 시간을 기준으로 한다.
    @Bean
    Clock clock() {
        return Clock.system(ZoneId.of("Asia/Seoul"));
    }
}

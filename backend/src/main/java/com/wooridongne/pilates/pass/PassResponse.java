package com.wooridongne.pilates.pass;

import java.time.LocalDate;

// 내 이용권 화면에 표시할 잔여 횟수, 만료일, 만료 여부다.
public record PassResponse(int remainingCount, LocalDate expiresOn, boolean expired) {}

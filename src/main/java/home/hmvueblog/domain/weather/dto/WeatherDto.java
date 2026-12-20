package home.hmvueblog.domain.weather.dto;

import lombok.Builder;
import lombok.Getter;

/**
 * 메인 홈 "오늘의 날씨" 위젯 응답 (Open-Meteo 응답을 화면에서 바로 쓰기 좋게 정리)
 */
@Getter
@Builder
public class WeatherDto {

    private String location;        // 표시용 위치 이름 (서울 / 현재 위치)

    private Double temperature;     // 현재 기온 (°C)
    private Double apparentTemperature; // 체감 온도 (°C)
    private Double tempMax;         // 오늘 최고 (°C)
    private Double tempMin;         // 오늘 최저 (°C)

    private Integer weatherCode;    // WMO 날씨 코드 (원본)
    private String description;     // 한글 날씨 설명 (맑음, 흐림, 비 ...)
    private String icon;            // 이모지 아이콘
    private boolean day;            // 낮/밤

    private Integer humidity;       // 습도 (%)
    private Double windSpeed;       // 풍속 (m/s)
    private Integer pressure;       // 해면기압 (hPa)
    private Double visibilityKm;    // 가시거리 (km)

    private String sunrise;         // 일출 (HH:mm)
    private String sunset;          // 일몰 (HH:mm)
    private Double uvIndex;         // 오늘 최대 자외선 지수

    private String observedAt;      // 관측 시각 (해당 지역 현지 시각, yyyy-MM-ddTHH:mm)
}

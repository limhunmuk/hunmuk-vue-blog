package home.hmvueblog.web.api.controller;

import home.hmvueblog.domain.weather.dto.WeatherDto;
import home.hmvueblog.web.api.service.WeatherService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 메인 홈 "오늘의 날씨" (로그인 없이 조회 가능 - SecurityConfig permitAll)
 *
 * GET /api/weather              → 서울
 * GET /api/weather?lat=..&lon=.. → 해당 좌표 (브라우저 위치 허용 시)
 */
@RestController
@RequestMapping("/api/weather")
@RequiredArgsConstructor
public class WeatherController {

    private final WeatherService weatherService;

    @GetMapping
    public ResponseEntity<WeatherDto> currentWeather(@RequestParam(required = false) Double lat,
                                                     @RequestParam(required = false) Double lon) {
        return ResponseEntity.ok(weatherService.getCurrentWeather(lat, lon));
    }
}

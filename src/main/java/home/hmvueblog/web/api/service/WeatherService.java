package home.hmvueblog.web.api.service;

import com.fasterxml.jackson.databind.JsonNode;
import home.hmvueblog.domain.weather.dto.WeatherDto;
import home.hmvueblog.web.config.exception.ServiceUnavailableException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 날씨 조회 (Open-Meteo, API 키 없음)
 *
 * - 브라우저가 외부 API 를 직접 부르지 않고 서버를 거치게 해서, 나중에 키가 필요한 API 로 바꿔도 화면은 그대로 둘 수 있게 함
 * - 좌표를 소수 2자리(약 1km)로 반올림해서 10분간 캐시 → 방문자가 많아도 외부 호출은 위치당 10분에 1번
 */
@Slf4j
@Service
public class WeatherService {

    /** 기본 위치: 서울 시청 */
    public static final double DEFAULT_LAT = 37.5665;
    public static final double DEFAULT_LON = 126.9780;

    private static final Duration CACHE_TTL = Duration.ofMinutes(10);
    private static final int CACHE_MAX_SIZE = 500;

    private final RestClient restClient;
    private final Map<String, CachedWeather> cache = new ConcurrentHashMap<>();

    private record CachedWeather(WeatherDto weather, Instant fetchedAt) {
        boolean isFresh() {
            return fetchedAt.plus(CACHE_TTL).isAfter(Instant.now());
        }
    }

    public WeatherService() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(3_000);
        factory.setReadTimeout(5_000);
        this.restClient = RestClient.builder()
                .baseUrl("https://api.open-meteo.com")
                .requestFactory(factory)
                .build();
    }

    /**
     * @param lat 위도 (null 이면 서울)
     * @param lon 경도 (null 이면 서울)
     */
    public WeatherDto getCurrentWeather(Double lat, Double lon) {
        boolean useDefault = lat == null || lon == null;
        double latitude = useDefault ? DEFAULT_LAT : lat;
        double longitude = useDefault ? DEFAULT_LON : lon;

        // NaN 은 모든 비교가 false 라서 '범위 안' 조건을 부정하는 형태로 검사
        if (!(latitude >= -90 && latitude <= 90) || !(longitude >= -180 && longitude <= 180)) {
            throw new IllegalArgumentException("위도/경도 값이 올바르지 않습니다.");
        }

        // 소수 2자리로 반올림 (캐시 키 겸, 정확한 좌표를 외부로 보내지 않기 위함)
        latitude = Math.round(latitude * 100) / 100.0;
        longitude = Math.round(longitude * 100) / 100.0;
        String location = useDefault ? "서울" : "현재 위치";
        String key = String.format(Locale.ROOT, "%.2f,%.2f", latitude, longitude);

        CachedWeather cached = cache.get(key);
        if (cached != null && cached.isFresh()) {
            return cached.weather();
        }

        try {
            WeatherDto weather = toDto(fetch(latitude, longitude), location);
            if (cache.size() >= CACHE_MAX_SIZE) {
                cache.clear(); // 단순 상한: 너무 많아지면 비움
            }
            cache.put(key, new CachedWeather(weather, Instant.now()));
            return weather;
        } catch (RestClientException | IllegalStateException e) {
            log.warn("날씨 조회 실패 ({}): {}", key, e.getMessage());
            if (cached != null) {
                return cached.weather(); // 외부 API 장애 시 조금 오래된 값이라도 보여줌
            }
            throw new ServiceUnavailableException("날씨 정보를 불러오지 못했습니다. 잠시 후 다시 시도해주세요.", e);
        }
    }

    private JsonNode fetch(double latitude, double longitude) {
        JsonNode body = restClient.get()
                .uri(uri -> uri.path("/v1/forecast")
                        .queryParam("latitude", latitude)
                        .queryParam("longitude", longitude)
                        .queryParam("current", "temperature_2m,relative_humidity_2m,apparent_temperature,is_day,"
                                + "weather_code,wind_speed_10m,pressure_msl,visibility")
                        .queryParam("daily", "sunrise,sunset,uv_index_max,temperature_2m_max,temperature_2m_min")
                        .queryParam("wind_speed_unit", "ms")
                        .queryParam("timezone", "auto")
                        .queryParam("forecast_days", 1)
                        .build())
                .retrieve()
                .body(JsonNode.class);

        if (body == null || !body.hasNonNull("current")) {
            throw new IllegalStateException("Open-Meteo 응답에 current 가 없습니다.");
        }
        return body;
    }

    private WeatherDto toDto(JsonNode body, String location) {
        JsonNode current = body.path("current");
        JsonNode daily = body.path("daily");

        int code = current.path("weather_code").asInt(-1);
        boolean isDay = current.path("is_day").asInt(1) == 1;
        Double visibility = number(current, "visibility");

        return WeatherDto.builder()
                .location(location)
                .temperature(number(current, "temperature_2m"))
                .apparentTemperature(number(current, "apparent_temperature"))
                .tempMax(firstNumber(daily, "temperature_2m_max"))
                .tempMin(firstNumber(daily, "temperature_2m_min"))
                .weatherCode(code)
                .description(describe(code))
                .icon(icon(code, isDay))
                .day(isDay)
                .humidity(current.hasNonNull("relative_humidity_2m") ? current.get("relative_humidity_2m").asInt() : null)
                .windSpeed(number(current, "wind_speed_10m"))
                .pressure(current.hasNonNull("pressure_msl") ? (int) Math.round(current.get("pressure_msl").asDouble()) : null)
                .visibilityKm(visibility != null ? Math.round(visibility / 100.0) / 10.0 : null)
                .sunrise(timeOnly(firstText(daily, "sunrise")))
                .sunset(timeOnly(firstText(daily, "sunset")))
                .uvIndex(firstNumber(daily, "uv_index_max"))
                .observedAt(current.path("time").asText(null))
                .build();
    }

    // ===== JSON 헬퍼 =====

    private static Double number(JsonNode node, String field) {
        return node.hasNonNull(field) ? node.get(field).asDouble() : null;
    }

    private static Double firstNumber(JsonNode node, String field) {
        JsonNode arr = node.path(field);
        return arr.isArray() && !arr.isEmpty() && !arr.get(0).isNull() ? arr.get(0).asDouble() : null;
    }

    private static String firstText(JsonNode node, String field) {
        JsonNode arr = node.path(field);
        return arr.isArray() && !arr.isEmpty() && !arr.get(0).isNull() ? arr.get(0).asText() : null;
    }

    /** "2026-12-13T07:37" → "07:37" */
    private static String timeOnly(String dateTime) {
        if (dateTime == null) return null;
        int t = dateTime.indexOf('T');
        return t >= 0 ? dateTime.substring(t + 1) : dateTime;
    }

    // ===== WMO 날씨 코드 → 한글 설명 / 아이콘 =====
    // https://open-meteo.com/en/docs (WMO Weather interpretation codes)

    private static String describe(int code) {
        return switch (code) {
            case 0 -> "맑음";
            case 1 -> "대체로 맑음";
            case 2 -> "구름 조금";
            case 3 -> "흐림";
            case 45, 48 -> "안개";
            case 51 -> "약한 이슬비";
            case 53 -> "이슬비";
            case 55 -> "강한 이슬비";
            case 56, 57 -> "어는 이슬비";
            case 61 -> "약한 비";
            case 63 -> "비";
            case 65 -> "강한 비";
            case 66, 67 -> "어는 비";
            case 71 -> "약한 눈";
            case 73 -> "눈";
            case 75 -> "강한 눈";
            case 77 -> "싸락눈";
            case 80 -> "약한 소나기";
            case 81 -> "소나기";
            case 82 -> "강한 소나기";
            case 85, 86 -> "소낙눈";
            case 95 -> "뇌우";
            case 96, 99 -> "우박 동반 뇌우";
            default -> "알 수 없음";
        };
    }

    private static String icon(int code, boolean isDay) {
        return switch (code) {
            case 0 -> isDay ? "☀️" : "🌙";
            case 1 -> isDay ? "🌤️" : "🌙";
            case 2 -> isDay ? "⛅" : "☁️";
            case 3 -> "☁️";
            case 45, 48 -> "🌫️";
            case 51, 53, 55, 80, 81 -> isDay ? "🌦️" : "🌧️";
            case 56, 57, 61, 63, 65, 66, 67, 82 -> "🌧️";
            case 71, 73, 75, 77, 85, 86 -> "🌨️";
            case 95, 96, 99 -> "⛈️";
            default -> "🌡️";
        };
    }
}

<script setup lang="ts">
/**
 * 메인 홈 "오늘의 날씨"
 *
 * - 기본: 서울 날씨 (GET /api/weather)
 * - 📍 버튼: 브라우저 위치 권한을 받아 현재 위치 날씨 (GET /api/weather?lat=..&lon=..)
 *   한 번 허용했으면 다음 방문부터는 자동으로 현재 위치 사용
 * - 서버가 Open-Meteo 를 10분 캐시하므로 새로고침 버튼을 여러 번 눌러도 외부 호출은 늘지 않음
 */
import { computed, onMounted, ref } from 'vue';
import apiClient from '@/stores/jwtStore';
import { errorMessage } from '@/utils/apiError';

interface Weather {
  location: string;
  temperature: number | null;
  apparentTemperature: number | null;
  tempMax: number | null;
  tempMin: number | null;
  weatherCode: number;
  description: string;
  icon: string;
  day: boolean;
  humidity: number | null;
  windSpeed: number | null;
  pressure: number | null;
  visibilityKm: number | null;
  sunrise: string | null;
  sunset: string | null;
  uvIndex: number | null;
  observedAt: string | null;
}

interface Coords {
  lat: number;
  lon: number;
}

const weather = ref<Weather | null>(null);
const loading = ref(false);
const error = ref('');
const locating = ref(false);
const coords = ref<Coords | null>(null);   // null 이면 서울
const lastUpdated = ref<Date | null>(null);

const fetchWeather = async () => {
  loading.value = true;
  error.value = '';
  try {
    const params = coords.value ? { lat: coords.value.lat, lon: coords.value.lon } : undefined;
    const { data } = await apiClient.get<Weather>('/weather', { params });
    weather.value = data;
    lastUpdated.value = new Date();
  } catch (e) {
    error.value = errorMessage(e, '날씨 정보를 불러오지 못했습니다.');
  } finally {
    loading.value = false;
  }
};

/** 브라우저 위치 → 좌표 (거절/실패 시 null) */
const getPosition = (): Promise<Coords | null> =>
    new Promise((resolve) => {
      if (!('geolocation' in navigator)) {
        resolve(null);
        return;
      }
      navigator.geolocation.getCurrentPosition(
          (pos) => resolve({ lat: pos.coords.latitude, lon: pos.coords.longitude }),
          () => resolve(null),
          { timeout: 8000, maximumAge: 10 * 60 * 1000 },
      );
    });

/** 📍 버튼: 현재 위치 ↔ 서울 전환 */
const toggleLocation = async () => {
  if (coords.value) {
    coords.value = null;
    await fetchWeather();
    return;
  }
  locating.value = true;
  const pos = await getPosition();
  locating.value = false;
  if (!pos) {
    alert('위치 정보를 가져올 수 없습니다.\n브라우저에서 위치 권한을 허용했는지 확인해주세요.');
    return;
  }
  coords.value = pos;
  await fetchWeather();
};

/** 이미 위치 권한을 허용한 사용자면 묻지 않고 현재 위치 사용 */
const alreadyGranted = async () => {
  try {
    const status = await navigator.permissions?.query({ name: 'geolocation' as PermissionName });
    return status?.state === 'granted';
  } catch {
    return false;
  }
};

onMounted(async () => {
  if (await alreadyGranted()) {
    coords.value = await getPosition();
  }
  await fetchWeather();
});

// ===== 표시용 =====

const fmt = (v: number | null | undefined, digits = 0) =>
    v === null || v === undefined ? '-' : v.toFixed(digits);

const tempClass = computed(() => {
  const t = weather.value?.temperature;
  if (t === null || t === undefined) return '';
  if (t >= 30) return 'temp-hot';
  if (t >= 23) return 'temp-warm';
  if (t >= 15) return 'temp-mild';
  if (t >= 5) return 'temp-cool';
  return 'temp-cold';
});

const uv = computed(() => {
  const v = weather.value?.uvIndex;
  if (v === null || v === undefined) return null;
  if (v < 3) return { label: '낮음', cls: 'uv-low' };
  if (v < 6) return { label: '보통', cls: 'uv-moderate' };
  if (v < 8) return { label: '높음', cls: 'uv-high' };
  return { label: '매우 높음', cls: 'uv-very-high' };
});

const updatedText = computed(() => {
  if (!lastUpdated.value) return '';
  return lastUpdated.value.toLocaleString('ko-KR', {
    year: 'numeric', month: 'long', day: 'numeric', hour: 'numeric', minute: '2-digit',
  });
});
</script>

<template>
  <section class="weather-section">
    <div class="weather-widget">
      <div class="weather-header">
        <h3><i class="fas fa-cloud"></i> 오늘의 날씨</h3>
        <div class="weather-actions">
          <button
              class="btn btn-ghost"
              :class="{ active: !!coords }"
              :disabled="loading || locating"
              :title="coords ? '서울 날씨 보기' : '현재 위치 날씨 보기'"
              @click="toggleLocation"
          >
            <i class="fas fa-location-arrow" :class="{ 'fa-beat': locating }"></i>
          </button>
          <button class="btn btn-ghost" :disabled="loading" title="새로고침" @click="fetchWeather">
            <i class="fas fa-sync-alt" :class="{ 'fa-spin': loading }"></i>
          </button>
        </div>
      </div>

      <!-- 첫 로딩 -->
      <div v-if="loading && !weather" class="weather-loading">
        <div class="spinner"></div>
        <span>날씨 정보 로딩 중...</span>
      </div>

      <!-- 오류 (이전 값이 없을 때) -->
      <div v-else-if="error && !weather" class="weather-error">
        <p>{{ error }}</p>
        <button class="btn btn-ghost" @click="fetchWeather">다시 시도</button>
      </div>

      <div v-else-if="weather" class="weather-content" :class="{ refreshing: loading }">
        <div class="weather-main">
          <div class="weather-info">
            <div class="weather-icon">{{ weather.icon }}</div>
            <div class="weather-temp">
              <span class="temperature" :class="tempClass">{{ fmt(weather.temperature, 1) }}°C</span>
              <div class="weather-desc">
                {{ weather.description }}
                <span v-if="weather.apparentTemperature !== null"> · 체감 {{ fmt(weather.apparentTemperature, 1) }}°C</span>
              </div>
              <div class="weather-location">
                <i class="fas fa-map-marker-alt"></i> {{ weather.location }}
              </div>
            </div>
          </div>
          <div v-if="weather.tempMax !== null" class="weather-minmax">
            <span class="max">최고 {{ fmt(weather.tempMax) }}°</span>
            <span class="min">최저 {{ fmt(weather.tempMin) }}°</span>
          </div>
        </div>

        <div class="weather-details">
          <div class="weather-item">
            <i class="fas fa-tint"></i>
            <div class="item-label">습도</div>
            <div class="item-value">{{ fmt(weather.humidity) }}%</div>
          </div>
          <div class="weather-item">
            <i class="fas fa-wind"></i>
            <div class="item-label">풍속</div>
            <div class="item-value">{{ fmt(weather.windSpeed, 1) }}m/s</div>
          </div>
          <div class="weather-item">
            <i class="fas fa-thermometer-half"></i>
            <div class="item-label">기압</div>
            <div class="item-value">{{ fmt(weather.pressure) }}hPa</div>
          </div>
          <div class="weather-item">
            <i class="fas fa-eye"></i>
            <div class="item-label">가시거리</div>
            <div class="item-value">{{ fmt(weather.visibilityKm, 1) }}km</div>
          </div>
        </div>

        <div class="weather-sun">
          <div class="sun-item">
            <i class="fas fa-sun sunrise"></i>
            <span>일출</span>
            <span>{{ weather.sunrise ?? '-' }}</span>
          </div>
          <div class="sun-item">
            <i class="fas fa-moon sunset"></i>
            <span>일몰</span>
            <span>{{ weather.sunset ?? '-' }}</span>
          </div>
        </div>

        <div v-if="uv" class="weather-uv">
          <div class="uv-info">
            <i class="fas fa-sun"></i>
            <span>자외선 지수 (오늘 최대)</span>
          </div>
          <div class="uv-value">
            <span class="uv-badge" :class="uv.cls">{{ uv.label }}</span>
            <span>{{ fmt(weather.uvIndex, 1) }}</span>
          </div>
        </div>

        <div class="weather-updated">
          <span v-if="error" class="weather-stale">갱신 실패 · </span>
          마지막 업데이트: {{ updatedText }} · 출처 Open-Meteo
        </div>
      </div>
    </div>
  </section>
</template>

<style scoped>
.weather-actions {
  display: flex;
  gap: 0.25rem;
}

.weather-actions .btn.active i {
  color: #60a5fa;
}

.weather-actions .btn:disabled {
  opacity: 0.6;
  cursor: default;
}

.weather-content.refreshing {
  opacity: 0.6;
  transition: opacity 0.2s;
}

.weather-minmax {
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  gap: 0.25rem;
  font-size: 0.875rem;
}

.weather-minmax .max {
  color: #f97316;
}

.weather-minmax .min {
  color: #60a5fa;
}

.weather-error {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 0.75rem;
  padding: 1.5rem;
  color: #fca5a5;
  text-align: center;
}

.weather-stale {
  color: #fca5a5;
}

@media (min-width: 768px) {
  .weather-details {
    grid-template-columns: repeat(4, 1fr);
  }
}
</style>

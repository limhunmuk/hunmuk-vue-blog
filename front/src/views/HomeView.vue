<script setup lang="ts">
import { computed } from 'vue';
import WeatherWidget from '@/components/WeatherWidget.vue';
import PostsGrid from '@/components/PostsGrid.vue';
import HeroSection from '@/components/portfolio/HeroSection.vue';
import ProjectCard from '@/components/portfolio/ProjectCard.vue';
import SkillMap from '@/components/portfolio/SkillMap.vue';
import { usePortfolio } from '@/composables/usePortfolio';

const { portfolio, loading, error, reload } = usePortfolio();

// 대표 프로젝트 (portfolio.json 의 featured), 최신순 6개
const featured = computed(() => (portfolio.value?.projects ?? []).filter((p) => p.featured).slice(0, 6));

// 홈 기술 스택: 핵심 카테고리만. Frontend 는 오래 쓴 JSP 등보다 지금 쓰는 기술(Vue.js, TypeScript)을 먼저
const HOME_SKILL_CATEGORIES = ['Backend', 'Framework', 'Database', 'Frontend', 'Infra / DevOps'];
const homeSkills = computed(() =>
    (portfolio.value?.skills ?? [])
        .filter((g) => HOME_SKILL_CATEGORIES.includes(g.category))
        .map((g) => (g.category === 'Frontend'
            ? { ...g, items: [...g.items].sort((a, b) => Number(b.inUse) - Number(a.inUse)) }
            : g)),
);
</script>

<template>
  <div class="container">
    <!-- 1. 누구인지 -->
    <HeroSection v-if="portfolio" :portfolio="portfolio" />
    <section v-else class="hero-placeholder">
      <p v-if="loading">불러오는 중...</p>
      <p v-else-if="error">{{ error }} <button class="btn btn-ghost" @click="reload">다시 시도</button></p>
    </section>

    <!-- 2. 뭘 만들었는지 -->
    <section v-if="featured.length" class="home-section">
      <div class="section-head">
        <h2>대표 프로젝트</h2>
        <router-link :to="{ name: 'projects' }" class="more">전체 {{ portfolio?.projects.length }}개 보기 →</router-link>
      </div>
      <div class="project-grid">
        <ProjectCard v-for="p in featured" :key="p.id" :project="p" compact />
      </div>
    </section>

    <!-- 3. 뭘 잘하는지 -->
    <section v-if="portfolio" class="home-section">
      <div class="section-head">
        <h2>기술 스택</h2>
        <router-link :to="{ name: 'about' }" class="more">경력 · 전체 기술 보기 →</router-link>
      </div>
      <p class="section-desc">프로젝트 이력에서 계산한 실제 사용 기간과 프로젝트 수입니다. 기술을 누르면 해당 프로젝트를 볼 수 있습니다.</p>
      <SkillMap :skills="homeSkills" :limit="5" />
    </section>

    <!-- 4. 블로그 -->
    <div class="home-bottom">
      <PostsGrid />
      <WeatherWidget />
    </div>
  </div>
</template>

<style scoped>
.hero-placeholder {
  padding: 4rem 0;
  text-align: center;
  color: #9ca3af;
}

.home-section {
  margin: 2.5rem 0;
}

.section-head {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  gap: 1rem;
  margin-bottom: 1rem;
}

.section-head h2 {
  margin: 0;
  font-size: 1.4rem;
  font-weight: 600;
}

.more {
  font-size: 0.85rem;
  color: #60a5fa;
  text-decoration: none;
  white-space: nowrap;
}

.more:hover {
  text-decoration: underline;
}

.section-desc {
  margin: -0.5rem 0 1rem;
  font-size: 0.85rem;
  color: #6b7280;
}

.project-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(20rem, 1fr));
  gap: 1rem;
}

.home-bottom {
  display: grid;
  grid-template-columns: minmax(0, 2fr) minmax(0, 1fr);
  gap: 1.5rem;
  align-items: start;
}

@media (max-width: 900px) {
  .home-bottom {
    grid-template-columns: 1fr;
  }
}
</style>

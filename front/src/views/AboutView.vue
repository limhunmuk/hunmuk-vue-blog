<script setup lang="ts">
/** 소개: 자기소개 + 경력 타임라인 + 전체 기술 스택 + 자격증 */
import CareerTimeline from '@/components/portfolio/CareerTimeline.vue';
import SkillMap from '@/components/portfolio/SkillMap.vue';
import { formatMonths, formatYm, usePortfolio } from '@/composables/usePortfolio';

const { portfolio, loading, error, reload } = usePortfolio();
</script>

<template>
  <div class="container about">
    <p v-if="loading && !portfolio" class="state">불러오는 중...</p>
    <p v-else-if="error && !portfolio" class="state">{{ error }} <button class="btn btn-ghost" @click="reload">다시 시도</button></p>

    <template v-else-if="portfolio">
      <header class="about-head">
        <h1>{{ portfolio.profile.name }} <span>{{ portfolio.profile.title }}</span></h1>
        <p class="sub">총 경력 {{ formatMonths(portfolio.stats.careerMonths) }} · 프로젝트 {{ portfolio.stats.projectCount }}개 · PL/PM {{ portfolio.stats.leadCount }}회</p>
        <div class="intro">
          <p v-for="line in portfolio.profile.summary" :key="line">{{ line }}</p>
        </div>
      </header>

      <section class="block">
        <h2><i class="fas fa-briefcase"></i> 경력</h2>
        <CareerTimeline :careers="portfolio.careers" :projects="portfolio.projects" />
      </section>

      <section class="block">
        <h2><i class="fas fa-code"></i> 기술 스택</h2>
        <p class="desc">숙련도 점수 대신, 프로젝트 이력에서 계산한 실제 사용 기간(겹치는 기간은 한 번만)과 프로젝트 수입니다.</p>
        <SkillMap :skills="portfolio.skills" />
      </section>

      <section v-if="portfolio.certifications.length" class="block">
        <h2><i class="fas fa-certificate"></i> 자격증</h2>
        <ul class="certs">
          <li v-for="c in portfolio.certifications" :key="c.name">
            <strong>{{ c.name }}</strong>
            <span>{{ c.issuer }} · {{ formatYm(c.date) }}</span>
          </li>
        </ul>
      </section>
    </template>
  </div>
</template>

<style scoped>
.about {
  padding-top: 2.5rem;
  padding-bottom: 3rem;
}

.state {
  padding: 4rem 0;
  text-align: center;
  color: #9ca3af;
}

.about-head h1 {
  margin: 0;
  font-size: 2rem;
}

.about-head h1 span {
  margin-left: 0.5rem;
  font-size: 1.1rem;
  font-weight: 500;
  color: #9ca3af;
}

.sub {
  margin: 0.35rem 0 1.25rem;
  font-size: 0.9rem;
  color: #60a5fa;
}

.intro {
  max-width: 48rem;
  color: #d1d5db;
}

.intro p {
  margin: 0 0 0.75rem;
}

.block {
  margin-top: 3rem;
}

.block h2 {
  display: flex;
  align-items: center;
  gap: 0.5rem;
  margin: 0 0 1.25rem;
  font-size: 1.35rem;
}

.block h2 i {
  font-size: 1rem;
  color: #60a5fa;
}

.desc {
  margin: -0.75rem 0 1rem;
  font-size: 0.85rem;
  color: #6b7280;
}

.certs {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(16rem, 1fr));
  gap: 0.75rem;
  margin: 0;
  padding: 0;
  list-style: none;
}

.certs li {
  display: flex;
  flex-direction: column;
  padding: 1rem;
  background-color: #111827;
  border: 1px solid #1f2937;
  border-radius: 0.5rem;
}

.certs span {
  font-size: 0.8rem;
  color: #9ca3af;
}
</style>

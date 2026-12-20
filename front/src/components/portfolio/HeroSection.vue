<script setup lang="ts">
/** 홈 첫 화면: 5초 안에 "누구고, 뭘 잘하고, 뭘 만들었는지" */
import { computed } from 'vue';
import type { Portfolio } from '@/composables/usePortfolio';
import { formatMonths } from '@/composables/usePortfolio';

const props = defineProps<{ portfolio: Portfolio }>();

const p = computed(() => props.portfolio.profile);
const s = computed(() => props.portfolio.stats);

// 가장 오래 쓴 핵심 기술 (Backend/Database 위주) + 지금 쓰는 프론트 기술
const HERO_FRONT_SKILLS = ['Vue.js'];
const keySkills = computed(() => {
  const allSkills = props.portfolio.skills.flatMap((g) => g.items);
  const backend = props.portfolio.skills
      .filter((g) => ['Backend', 'Framework', 'Database'].includes(g.category))
      .flatMap((g) => g.items)
      .sort((a, b) => b.months - a.months)
      .slice(0, 6);
  const front = allSkills.filter((sk) => HERO_FRONT_SKILLS.includes(sk.name));
  return [...backend, ...front];
});
</script>

<template>
  <section class="hero">
    <p class="hero-eyebrow">{{ p.currentPosition }}</p>
    <h1 class="hero-name">
      {{ p.name }}
      <span class="hero-title">{{ p.title }}</span>
    </h1>
    <p class="hero-headline">{{ p.headline }}</p>

    <ul class="hero-skills" aria-label="핵심 기술">
      <li v-for="skill in keySkills" :key="skill.name">
        <router-link :to="{ name: 'projects', query: { skill: skill.name } }" :title="`${skill.name} 사용 프로젝트 보기`">
          {{ skill.name }}
        </router-link>
      </li>
    </ul>

    <div class="hero-stats">
      <div class="stat">
        <strong>{{ formatMonths(s.careerMonths) }}</strong>
        <span>총 경력</span>
      </div>
      <div class="stat">
        <strong>{{ s.projectCount }}</strong>
        <span>프로젝트</span>
      </div>
      <div class="stat">
        <strong>{{ s.leadCount }}</strong>
        <span>PL · PM 수행</span>
      </div>
      <div class="stat">
        <strong>{{ s.skillCount }}</strong>
        <span>실무 사용 기술</span>
      </div>
    </div>

    <div class="hero-actions">
      <router-link :to="{ name: 'projects' }" class="btn btn-primary">
        <i class="fas fa-layer-group"></i> 프로젝트 보기
      </router-link>
      <router-link :to="{ name: 'about' }" class="btn btn-outline">
        <i class="fas fa-user"></i> 경력 · 기술
      </router-link>
      <a v-if="p.githubUrl" :href="p.githubUrl" target="_blank" rel="noopener" class="btn btn-outline">
        <i class="fab fa-github"></i> GitHub
      </a>
      <a v-if="p.contactEmail" :href="`mailto:${p.contactEmail}`" class="btn btn-outline">
        <i class="fas fa-envelope"></i> 연락하기
      </a>
      <a v-if="p.resumeUrl" :href="p.resumeUrl" target="_blank" rel="noopener" class="btn btn-outline">
        <i class="fas fa-file-pdf"></i> 이력서
      </a>
    </div>
  </section>
</template>

<style scoped>
.hero {
  padding: 3.5rem 0 2.5rem;
  border-bottom: 1px solid #1f2937;
}

.hero-eyebrow {
  margin: 0 0 0.5rem;
  font-size: 0.85rem;
  color: #60a5fa;
  letter-spacing: 0.02em;
}

.hero-name {
  margin: 0;
  font-size: 2.5rem;
  font-weight: 700;
  line-height: 1.2;
}

.hero-title {
  display: block;
  margin-top: 0.25rem;
  font-size: 1.25rem;
  font-weight: 500;
  color: #9ca3af;
}

.hero-headline {
  margin: 1rem 0 1.25rem;
  max-width: 44rem;
  font-size: 1.1rem;
  color: #d1d5db;
}

.hero-skills {
  display: flex;
  flex-wrap: wrap;
  gap: 0.5rem;
  margin: 0 0 1.75rem;
  padding: 0;
  list-style: none;
}

.hero-skills a {
  display: inline-block;
  padding: 0.25rem 0.75rem;
  font-size: 0.85rem;
  color: #bfdbfe;
  text-decoration: none;
  background-color: rgba(37, 99, 235, 0.15);
  border: 1px solid rgba(96, 165, 250, 0.35);
  border-radius: 999px;
  transition: background-color 0.15s;
}

.hero-skills a:hover {
  background-color: rgba(37, 99, 235, 0.3);
}

.hero-stats {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 1rem;
  max-width: 44rem;
  margin-bottom: 1.75rem;
}

.stat {
  display: flex;
  flex-direction: column;
  gap: 0.15rem;
  padding: 0.9rem 1rem;
  background-color: #111827;
  border: 1px solid #1f2937;
  border-radius: 0.5rem;
}

.stat strong {
  font-size: 1.35rem;
  font-weight: 700;
  color: #f9fafb;
}

.stat span {
  font-size: 0.8rem;
  color: #9ca3af;
}

.hero-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 0.75rem;
}

.hero-actions .btn {
  display: inline-flex;
  align-items: center;
  gap: 0.4rem;
  text-decoration: none;
}

@media (max-width: 640px) {
  .hero-name {
    font-size: 2rem;
  }

  .hero-stats {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}
</style>

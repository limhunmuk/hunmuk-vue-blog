<script setup lang="ts">
/**
 * 프로젝트 전체 목록
 * 필터는 URL 쿼리와 동기화 (?skill=JPA&role=lead&company=...) → 링크 공유·뒤로가기 가능
 */
import { computed, nextTick, watch } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import ProjectCard from '@/components/portfolio/ProjectCard.vue';
import { usePortfolio } from '@/composables/usePortfolio';

const route = useRoute();
const router = useRouter();
const { portfolio, loading, error, reload } = usePortfolio();

const ROLE_FILTERS = [
  { value: '', label: '전체' },
  { value: 'lead', label: 'PL · PM' },
  { value: 'dev', label: '개발' },
  { value: 'proposal', label: '제안' },
  { value: 'ops', label: '운영' },
] as const;

const q = (key: string) => (typeof route.query[key] === 'string' ? (route.query[key] as string) : '');
const skill = computed(() => q('skill'));
const role = computed(() => q('role'));
const company = computed(() => q('company'));

const setQuery = (patch: Record<string, string>) => {
  const next: Record<string, string> = { skill: skill.value, role: role.value, company: company.value, ...patch };
  Object.keys(next).forEach((k) => !next[k] && delete next[k]);
  router.replace({ query: next });
};

const matchRole = (r: string, type: string, filter: string) => {
  switch (filter) {
    case 'lead': return r.includes('PL') || r.includes('PM');
    case 'dev': return r.includes('개발') || r.includes('팀원') || r.includes('기술지원');
    case 'proposal': return type.includes('제안');
    case 'ops': return type.includes('운영');
    default: return true;
  }
};

const filtered = computed(() =>
    (portfolio.value?.projects ?? []).filter((p) =>
        (!skill.value || p.stack.includes(skill.value)) &&
        (!company.value || p.company === company.value) &&
        matchRole(p.role, p.type, role.value)),
);

// 자주 쓴 기술 (필터 칩)
const skillChips = computed(() =>
    (portfolio.value?.skills ?? []).flatMap((g) => g.items)
        .sort((a, b) => b.projectCount - a.projectCount)
        .slice(0, 14)
        .map((s) => s.name),
);

// 경력 화면에서 #프로젝트id 로 들어오면 해당 카드로 스크롤
watch([() => route.hash, portfolio], async () => {
  if (!route.hash || !portfolio.value) return;
  await nextTick();
  document.getElementById(route.hash.slice(1))?.scrollIntoView({ behavior: 'smooth', block: 'center' });
}, { immediate: true });
</script>

<template>
  <div class="container projects">
    <header class="page-head">
      <h1>프로젝트</h1>
      <p v-if="portfolio">총 {{ portfolio.projects.length }}개 · 현재 {{ filtered.length }}개 표시</p>
    </header>

    <p v-if="loading && !portfolio" class="state">불러오는 중...</p>
    <p v-else-if="error && !portfolio" class="state">{{ error }} <button class="btn btn-ghost" @click="reload">다시 시도</button></p>

    <template v-else-if="portfolio">
      <div class="filters">
        <div class="filter-row" role="group" aria-label="역할">
          <button v-for="f in ROLE_FILTERS" :key="f.value" type="button" class="chip"
                  :class="{ on: role === f.value }" @click="setQuery({ role: f.value })">
            {{ f.label }}
          </button>
        </div>
        <div class="filter-row" role="group" aria-label="기술">
          <button v-for="s in skillChips" :key="s" type="button" class="chip small"
                  :class="{ on: skill === s }" @click="setQuery({ skill: skill === s ? '' : s })">
            {{ s }}
          </button>
        </div>
        <p v-if="skill || company" class="active-filter">
          <span v-if="skill">기술: <strong>{{ skill }}</strong></span>
          <span v-if="company">회사: <strong>{{ company }}</strong></span>
          <button type="button" class="clear" @click="setQuery({ skill: '', company: '' })">필터 해제 ✕</button>
        </p>
      </div>

      <p v-if="!filtered.length" class="state">조건에 맞는 프로젝트가 없습니다.</p>
      <div v-else class="grid">
        <ProjectCard v-for="p in filtered" :id="p.id" :key="p.id" :project="p" :highlight="skill" />
      </div>
    </template>
  </div>
</template>

<style scoped>
.projects {
  padding-top: 2.5rem;
  padding-bottom: 3rem;
}

.page-head h1 {
  margin: 0;
  font-size: 2rem;
}

.page-head p {
  margin: 0.25rem 0 0;
  font-size: 0.85rem;
  color: #9ca3af;
}

.state {
  padding: 3rem 0;
  text-align: center;
  color: #9ca3af;
}

.filters {
  margin: 1.5rem 0;
}

.filter-row {
  display: flex;
  flex-wrap: wrap;
  gap: 0.4rem;
  margin-bottom: 0.6rem;
}

.chip {
  padding: 0.3rem 0.8rem;
  font-size: 0.85rem;
  color: #d1d5db;
  background-color: #111827;
  border: 1px solid #374151;
  border-radius: 999px;
  cursor: pointer;
}

.chip.small {
  padding: 0.2rem 0.65rem;
  font-size: 0.78rem;
}

.chip:hover {
  border-color: #60a5fa;
}

.chip.on {
  color: #fff;
  background-color: #2563eb;
  border-color: #2563eb;
}

.active-filter {
  display: flex;
  align-items: center;
  gap: 1rem;
  font-size: 0.85rem;
  color: #9ca3af;
}

.active-filter strong {
  color: #f9fafb;
}

.clear {
  padding: 0;
  font-size: 0.8rem;
  color: #60a5fa;
  background: none;
  border: none;
  cursor: pointer;
}

.grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(20rem, 1fr));
  gap: 1rem;
}
</style>

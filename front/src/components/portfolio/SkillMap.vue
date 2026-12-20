<script setup lang="ts">
/**
 * 기술 스택: 숙련도 % 대신 "실제 프로젝트에서 쓴 기간 · 프로젝트 수" (서버가 프로젝트 이력에서 계산)
 * 막대 길이 = 그 카테고리에서 가장 오래 쓴 기술 대비 사용 기간
 */
import type { SkillGroup } from '@/composables/usePortfolio';
import { formatMonths, formatYm } from '@/composables/usePortfolio';

const props = withDefaults(defineProps<{ skills: SkillGroup[]; limit?: number }>(), { limit: 0 });

const items = (g: SkillGroup) => (props.limit > 0 ? g.items.slice(0, props.limit) : g.items);
const maxMonths = (g: SkillGroup) => Math.max(...g.items.map((s) => s.months), 1);
</script>

<template>
  <div class="skill-map">
    <section v-for="group in props.skills" :key="group.category" class="skill-group">
      <h3>{{ group.category }}</h3>
      <ul>
        <li v-for="skill in items(group)" :key="skill.name">
          <router-link :to="{ name: 'projects', query: { skill: skill.name } }" class="skill-row"
                       :title="`${skill.name} 사용 프로젝트 ${skill.projectCount}개 보기`">
            <span class="skill-name">
              {{ skill.name }}
              <span v-if="skill.inUse" class="in-use" title="현재 진행 중인 프로젝트에서 사용">●</span>
            </span>
            <span class="bar" aria-hidden="true">
              <span class="fill" :style="{ width: `${Math.max(6, (skill.months / maxMonths(group)) * 100)}%` }"></span>
            </span>
            <span class="skill-meta">
              {{ formatMonths(skill.months) }} · {{ skill.projectCount }}개
              <span class="last">{{ skill.inUse ? '사용 중' : `~${formatYm(skill.lastUsed)}` }}</span>
            </span>
          </router-link>
        </li>
      </ul>
    </section>
  </div>
</template>

<style scoped>
.skill-map {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(20rem, 1fr));
  gap: 1.25rem;
}

.skill-group {
  padding: 1.25rem;
  background-color: #111827;
  border: 1px solid #1f2937;
  border-radius: 0.75rem;
}

.skill-group h3 {
  margin: 0 0 0.75rem;
  font-size: 0.9rem;
  font-weight: 600;
  color: #60a5fa;
}

ul {
  margin: 0;
  padding: 0;
  list-style: none;
}

.skill-row {
  display: grid;
  grid-template-columns: 6.5rem 1fr auto;
  align-items: center;
  gap: 0.75rem;
  padding: 0.35rem 0.25rem;
  color: inherit;
  text-decoration: none;
  border-radius: 0.375rem;
}

.skill-row:hover {
  background-color: #1f2937;
}

.skill-name {
  font-size: 0.85rem;
  color: #f3f4f6;
  white-space: nowrap;
}

.in-use {
  font-size: 0.55rem;
  color: #34d399;
  vertical-align: middle;
}

.bar {
  height: 0.4rem;
  background-color: #1f2937;
  border-radius: 999px;
  overflow: hidden;
}

.fill {
  display: block;
  height: 100%;
  background: linear-gradient(90deg, #2563eb, #60a5fa);
  border-radius: 999px;
}

.skill-meta {
  font-size: 0.75rem;
  color: #9ca3af;
  white-space: nowrap;
}

.last {
  margin-left: 0.25rem;
  color: #6b7280;
}
</style>

<script setup lang="ts">
import { ref } from 'vue';
import type { Project } from '@/composables/usePortfolio';
import { formatPeriod } from '@/composables/usePortfolio';

const props = withDefaults(defineProps<{ project: Project; highlight?: string; compact?: boolean }>(), {
  highlight: '',
  compact: false,
});

const expanded = ref(false);
const isLead = (role: string) => role.includes('PL') || role.includes('PM');
</script>

<template>
  <article class="project-card" :class="{ compact: props.compact }">
    <header class="card-head">
      <div class="badges">
        <span class="badge role" :class="{ lead: isLead(props.project.role) }">{{ props.project.role }}</span>
        <span class="badge type">{{ props.project.type }}</span>
        <span v-if="!props.project.end" class="badge live">진행 중</span>
      </div>
      <span class="period">{{ formatPeriod(props.project.start, props.project.end) }}</span>
    </header>

    <h3 class="name">
      <a v-if="props.project.link" :href="props.project.link" target="_blank" rel="noopener">
        {{ props.project.name }} <i class="fas fa-external-link-alt"></i>
      </a>
      <template v-else>{{ props.project.name }}</template>
    </h3>
    <p class="company">{{ props.project.company }}</p>
    <p class="summary">{{ props.project.summary }}</p>

    <ul v-if="props.project.achievements.length" class="achievements">
      <li v-for="a in props.project.achievements" :key="a"><i class="fas fa-chart-line"></i> {{ a }}</li>
    </ul>

    <template v-if="!props.compact">
      <button v-if="props.project.tasks.length" class="toggle" type="button" @click="expanded = !expanded">
        {{ expanded ? '주요 업무 접기' : `주요 업무 ${props.project.tasks.length}개 보기` }}
        <i :class="expanded ? 'fas fa-chevron-up' : 'fas fa-chevron-down'"></i>
      </button>
      <ul v-if="expanded" class="tasks">
        <li v-for="t in props.project.tasks" :key="t">{{ t }}</li>
      </ul>
    </template>

    <ul v-if="props.project.stack.length" class="stack">
      <li v-for="tech in props.project.stack" :key="tech" :class="{ hit: tech === props.highlight }">
        <router-link :to="{ name: 'projects', query: { skill: tech } }">{{ tech }}</router-link>
      </li>
    </ul>
  </article>
</template>

<style scoped>
.project-card {
  display: flex;
  flex-direction: column;
  gap: 0.5rem;
  padding: 1.25rem;
  background-color: #111827;
  border: 1px solid #1f2937;
  border-radius: 0.75rem;
  transition: border-color 0.15s, transform 0.15s;
}

.project-card:hover {
  border-color: #374151;
  transform: translateY(-2px);
}

.card-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 0.5rem;
  flex-wrap: wrap;
}

.badges {
  display: flex;
  gap: 0.35rem;
  flex-wrap: wrap;
}

.badge {
  padding: 0.1rem 0.5rem;
  font-size: 0.72rem;
  font-weight: 600;
  border-radius: 0.25rem;
  background-color: #1f2937;
  color: #9ca3af;
}

.badge.role.lead {
  background-color: rgba(37, 99, 235, 0.2);
  color: #93c5fd;
}

.badge.live {
  background-color: rgba(16, 185, 129, 0.15);
  color: #6ee7b7;
}

.period {
  font-size: 0.78rem;
  color: #6b7280;
}

.name {
  margin: 0.25rem 0 0;
  font-size: 1.1rem;
  font-weight: 600;
}

.name a {
  color: #f9fafb;
  text-decoration: none;
}

.name a:hover {
  color: #60a5fa;
}

.name i {
  font-size: 0.7rem;
  color: #6b7280;
}

.company {
  margin: 0;
  font-size: 0.8rem;
  color: #6b7280;
}

.summary {
  margin: 0;
  font-size: 0.9rem;
  color: #d1d5db;
}

.achievements {
  margin: 0;
  padding: 0;
  list-style: none;
  font-size: 0.85rem;
  color: #6ee7b7;
}

.toggle {
  align-self: flex-start;
  padding: 0;
  font-size: 0.8rem;
  color: #60a5fa;
  background: none;
  border: none;
  cursor: pointer;
}

.tasks {
  margin: 0;
  padding-left: 1.1rem;
  font-size: 0.85rem;
  color: #d1d5db;
}

.stack {
  display: flex;
  flex-wrap: wrap;
  gap: 0.35rem;
  margin: auto 0 0;
  padding: 0.5rem 0 0;
  list-style: none;
}

.stack a {
  display: inline-block;
  padding: 0.1rem 0.5rem;
  font-size: 0.75rem;
  color: #9ca3af;
  text-decoration: none;
  border: 1px solid #374151;
  border-radius: 999px;
}

.stack a:hover {
  color: #f9fafb;
  border-color: #60a5fa;
}

.stack li.hit a {
  color: #f9fafb;
  border-color: #60a5fa;
  background-color: rgba(37, 99, 235, 0.25);
}
</style>

<script setup lang="ts">
import type { Career, Project } from '@/composables/usePortfolio';
import { formatMonths, formatPeriod } from '@/composables/usePortfolio';

const props = defineProps<{ careers: Career[]; projects: Project[] }>();

const projectsOf = (company: string) => props.projects.filter((p) => p.company === company);
</script>

<template>
  <ol class="timeline">
    <li v-for="c in props.careers" :key="c.company + c.start" class="item" :class="{ current: c.current }">
      <span class="dot" aria-hidden="true"></span>
      <div class="head">
        <h3>{{ c.company }}</h3>
        <span class="position">{{ c.position }}</span>
      </div>
      <p class="period">
        {{ formatPeriod(c.start, c.end) }} · {{ formatMonths(c.months) }}
        <span v-if="c.current" class="badge">재직 중</span>
      </p>
      <ul class="summary">
        <li v-for="line in c.summary" :key="line">{{ line }}</li>
      </ul>
      <p v-if="projectsOf(c.company).length" class="projects">
        <i class="fas fa-folder-open"></i>
        <router-link v-for="p in projectsOf(c.company)" :key="p.id"
                     :to="{ name: 'projects', query: { company: c.company }, hash: `#${p.id}` }">
          {{ p.name }}
        </router-link>
      </p>
    </li>
  </ol>
</template>

<style scoped>
.timeline {
  position: relative;
  margin: 0;
  padding: 0 0 0 1.5rem;
  list-style: none;
  border-left: 2px solid #1f2937;
}

.item {
  position: relative;
  padding: 0 0 1.75rem 0.5rem;
}

.dot {
  position: absolute;
  top: 0.45rem;
  left: -2.05rem;
  width: 0.85rem;
  height: 0.85rem;
  background-color: #374151;
  border: 2px solid #000;
  border-radius: 50%;
}

.item.current .dot {
  background-color: #34d399;
}

.head {
  display: flex;
  align-items: baseline;
  flex-wrap: wrap;
  gap: 0.5rem;
}

.head h3 {
  margin: 0;
  font-size: 1.05rem;
  font-weight: 600;
}

.position {
  font-size: 0.85rem;
  color: #9ca3af;
}

.period {
  margin: 0.15rem 0 0.5rem;
  font-size: 0.8rem;
  color: #6b7280;
}

.badge {
  margin-left: 0.25rem;
  padding: 0.05rem 0.4rem;
  font-size: 0.7rem;
  color: #6ee7b7;
  background-color: rgba(16, 185, 129, 0.15);
  border-radius: 0.25rem;
}

.summary {
  margin: 0;
  padding-left: 1.1rem;
  font-size: 0.875rem;
  color: #d1d5db;
}

.projects {
  display: flex;
  flex-wrap: wrap;
  gap: 0.35rem 0.75rem;
  margin: 0.5rem 0 0;
  font-size: 0.8rem;
}

.projects i {
  color: #6b7280;
}

.projects a {
  color: #93c5fd;
  text-decoration: none;
}

.projects a:hover {
  text-decoration: underline;
}
</style>

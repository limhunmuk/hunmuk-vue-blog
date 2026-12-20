/**
 * 포트폴리오 데이터 (GET /api/portfolio)
 * 홈 / 소개 / 프로젝트 화면이 같이 쓰므로 한 번만 불러와서 공유한다.
 * 원본은 서버의 src/main/resources/portfolio/portfolio.json
 */
import { ref } from 'vue';
import apiClient from '@/stores/jwtStore';
import { errorMessage } from '@/utils/apiError';

export interface Profile {
  name: string;
  title: string;
  headline: string;
  summary: string[];
  currentPosition: string;
  githubUrl: string;
  contactEmail: string;
  resumeUrl: string;
}

export interface Stats {
  careerMonths: number;
  projectCount: number;
  leadCount: number;
  skillCount: number;
}

export interface Career {
  company: string;
  position: string;
  start: string;
  end: string | null;
  current: boolean;
  months: number;
  summary: string[];
}

export interface Project {
  id: string;
  name: string;
  company: string;
  start: string;
  end: string | null;
  role: string;
  type: string;
  featured: boolean;
  summary: string;
  tasks: string[];
  stack: string[];
  achievements: string[];
  link: string;
}

export interface Skill {
  name: string;
  months: number;
  projectCount: number;
  projectIds: string[];
  firstUsed: string;
  lastUsed: string | null;
  inUse: boolean;
}

export interface SkillGroup {
  category: string;
  items: Skill[];
}

export interface Certification {
  name: string;
  issuer: string;
  date: string;
}

export interface Portfolio {
  profile: Profile;
  stats: Stats;
  careers: Career[];
  projects: Project[];
  skills: SkillGroup[];
  certifications: Certification[];
}

const portfolio = ref<Portfolio | null>(null);
const loading = ref(false);
const error = ref('');
let pending: Promise<void> | null = null;

const load = () => {
  if (portfolio.value) return Promise.resolve();
  if (pending) return pending;
  loading.value = true;
  error.value = '';
  pending = apiClient.get<Portfolio>('/portfolio')
      .then(({ data }) => {
        portfolio.value = data;
      })
      .catch((e) => {
        error.value = errorMessage(e, '포트폴리오 정보를 불러오지 못했습니다.');
      })
      .finally(() => {
        loading.value = false;
        pending = null;
      });
  return pending;
};

export function usePortfolio() {
  load();
  return { portfolio, loading, error, reload: () => { portfolio.value = null; return load(); } };
}

/** 개월 수 → "12년 9개월" */
export function formatMonths(months: number): string {
  const y = Math.floor(months / 12);
  const m = months % 12;
  if (y === 0) return `${m}개월`;
  return m === 0 ? `${y}년` : `${y}년 ${m}개월`;
}

/** "2024-05" → "2024.05" */
export function formatYm(ym: string | null | undefined): string {
  return ym ? ym.replace('-', '.') : '';
}

export function formatPeriod(start: string, end: string | null): string {
  return `${formatYm(start)} ~ ${end ? formatYm(end) : '현재'}`;
}

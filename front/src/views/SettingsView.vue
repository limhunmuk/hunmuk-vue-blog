<script setup lang="ts">
/**
 * 설정 (로그인 필요 - 라우터 가드)
 *  1. 프로필 설정 : 닉네임, 휴대폰, 주소           → PUT    /api/me
 *  2. 비밀번호 변경 : 현재 비밀번호 확인 후 변경     → PUT    /api/me/password
 *  3. 위험 구역 : 회원 탈퇴 (비밀번호 + 동의 체크)   → DELETE /api/me
 */
import { computed, onMounted, reactive, ref } from 'vue';
import { useRouter } from 'vue-router';
import apiClient from '@/stores/jwtStore.ts';
import { useAuthStore } from '@/stores/authStore.ts';
import { errorMessage } from '@/utils/apiError.ts';

type Notice = { type: 'success' | 'error'; text: string } | null;

const router = useRouter();
const authStore = useAuthStore();
const loading = ref(true);

// ---------- 1. 프로필 ----------
const account = reactive({ loginId: '', name: '' });
const profileForm = reactive({ nickName: '', phoneNo: '', addr: '', addrDtl: '' });
const profileSaving = ref(false);
const profileNotice = ref<Notice>(null);

const fetchMe = async () => {
  loading.value = true;
  try {
    const { data } = await apiClient.get('/me');
    account.loginId = data.loginId ?? '';
    account.name = data.name ?? '';
    profileForm.nickName = data.nickName ?? '';
    profileForm.phoneNo = data.phoneNo ?? '';
    profileForm.addr = data.addr ?? '';
    profileForm.addrDtl = data.addrDtl ?? '';
  } catch (error) {
    alert(errorMessage(error, '내 정보를 불러오지 못했습니다.'));
  } finally {
    loading.value = false;
  }
};

onMounted(fetchMe);

const saveProfile = async () => {
  profileNotice.value = null;
  if (!profileForm.nickName.trim()) {
    profileNotice.value = { type: 'error', text: '닉네임을 입력해주세요.' };
    return;
  }
  profileSaving.value = true;
  try {
    const { data } = await apiClient.put('/me', profileForm);
    authStore.updateMember(data); // 헤더 닉네임 등 화면에 바로 반영
    profileNotice.value = { type: 'success', text: '프로필이 저장되었습니다.' };
  } catch (error) {
    profileNotice.value = { type: 'error', text: errorMessage(error, '프로필 저장에 실패했습니다.') };
  } finally {
    profileSaving.value = false;
  }
};

// ---------- 2. 비밀번호 ----------
const pwForm = reactive({ currentPassword: '', newPassword: '', confirmPassword: '' });
const pwSaving = ref(false);
const pwNotice = ref<Notice>(null);
const showPw = ref(false);

const pwMismatch = computed(() => !!pwForm.confirmPassword && pwForm.newPassword !== pwForm.confirmPassword);
const pwTooShort = computed(() => !!pwForm.newPassword && pwForm.newPassword.length < 8);

const changePassword = async () => {
  pwNotice.value = null;
  if (!pwForm.currentPassword || !pwForm.newPassword || !pwForm.confirmPassword) {
    pwNotice.value = { type: 'error', text: '모든 항목을 입력해주세요.' };
    return;
  }
  if (pwTooShort.value) {
    pwNotice.value = { type: 'error', text: '새 비밀번호는 8자 이상이어야 합니다.' };
    return;
  }
  if (pwMismatch.value) {
    pwNotice.value = { type: 'error', text: '새 비밀번호와 확인이 일치하지 않습니다.' };
    return;
  }
  pwSaving.value = true;
  try {
    await apiClient.put('/me/password', pwForm);
    pwForm.currentPassword = '';
    pwForm.newPassword = '';
    pwForm.confirmPassword = '';
    pwNotice.value = { type: 'success', text: '비밀번호가 변경되었습니다. 다음 로그인부터 새 비밀번호를 사용하세요.' };
  } catch (error) {
    pwNotice.value = { type: 'error', text: errorMessage(error, '비밀번호 변경에 실패했습니다.') };
  } finally {
    pwSaving.value = false;
  }
};

// ---------- 3. 회원 탈퇴 ----------
const withdrawOpen = ref(false);
const withdrawPassword = ref('');
const withdrawAgree = ref(false);
const withdrawing = ref(false);
const withdrawNotice = ref<Notice>(null);

const cancelWithdraw = () => {
  withdrawOpen.value = false;
  withdrawPassword.value = '';
  withdrawAgree.value = false;
  withdrawNotice.value = null;
};

const withdraw = async () => {
  withdrawNotice.value = null;
  if (!withdrawPassword.value) {
    withdrawNotice.value = { type: 'error', text: '비밀번호를 입력해주세요.' };
    return;
  }
  if (!withdrawAgree.value) {
    withdrawNotice.value = { type: 'error', text: '안내 사항에 동의해주세요.' };
    return;
  }
  if (!confirm('정말 탈퇴하시겠습니까? 이 작업은 되돌릴 수 없습니다.')) return;

  withdrawing.value = true;
  try {
    await apiClient.delete('/me', { data: { password: withdrawPassword.value } });
    authStore.logout();
    alert('탈퇴가 완료되었습니다. 그동안 이용해주셔서 감사합니다.');
    router.replace({ name: 'home' });
  } catch (error) {
    withdrawNotice.value = { type: 'error', text: errorMessage(error, '탈퇴 처리에 실패했습니다.') };
  } finally {
    withdrawing.value = false;
  }
};
</script>

<template>
  <div class="container settings">
    <div class="page-header">
      <h1>설정</h1>
      <router-link :to="{ name: 'profile' }" class="btn btn-outline">
        <i class="fas fa-user"></i>
        내 프로필
      </router-link>
    </div>

    <!-- 1. 프로필 설정 -->
    <form class="card" :class="{ 'is-loading': loading }" @submit.prevent="saveProfile">
      <div class="card-header">
        <h2>프로필 설정</h2>
        <p>다른 사용자에게 보이는 정보와 연락처를 관리합니다.</p>
      </div>

      <div class="grid">
        <div class="field">
          <label for="loginId">아이디(이메일)</label>
          <input id="loginId" type="text" :value="account.loginId" disabled>
          <small>아이디는 변경할 수 없습니다.</small>
        </div>
        <div class="field">
          <label for="name">이름</label>
          <input id="name" type="text" :value="account.name" disabled>
        </div>
        <div class="field">
          <label for="nickName">닉네임 <span class="required">*</span></label>
          <input id="nickName" type="text" v-model="profileForm.nickName" maxlength="20" placeholder="닉네임">
          <small>게시글 작성자와 헤더에 표시됩니다. (20자 이하)</small>
        </div>
        <div class="field">
          <label for="phoneNo">휴대폰</label>
          <input id="phoneNo" type="tel" v-model="profileForm.phoneNo" maxlength="20" placeholder="010-0000-0000">
        </div>
        <div class="field">
          <label for="addr">주소</label>
          <input id="addr" type="text" v-model="profileForm.addr" maxlength="50" placeholder="주소">
        </div>
        <div class="field">
          <label for="addrDtl">상세 주소</label>
          <input id="addrDtl" type="text" v-model="profileForm.addrDtl" maxlength="100" placeholder="상세 주소">
        </div>
      </div>

      <div class="card-footer">
        <p v-if="profileNotice" class="notice" :class="profileNotice.type" role="status">{{ profileNotice.text }}</p>
        <button type="submit" class="btn btn-primary" :disabled="profileSaving || loading">
          <i class="fas" :class="profileSaving ? 'fa-spinner fa-spin' : 'fa-save'"></i>
          저장
        </button>
      </div>
    </form>

    <!-- 2. 비밀번호 변경 -->
    <form class="card" @submit.prevent="changePassword">
      <div class="card-header">
        <h2>비밀번호 변경</h2>
        <p>현재 비밀번호를 확인한 뒤 새 비밀번호로 변경합니다.</p>
      </div>

      <div class="grid">
        <div class="field full">
          <label for="currentPassword">현재 비밀번호</label>
          <input id="currentPassword" :type="showPw ? 'text' : 'password'" v-model="pwForm.currentPassword" autocomplete="current-password">
        </div>
        <div class="field">
          <label for="newPassword">새 비밀번호</label>
          <input id="newPassword" :type="showPw ? 'text' : 'password'" v-model="pwForm.newPassword" autocomplete="new-password" :class="{ invalid: pwTooShort }">
          <small :class="{ warn: pwTooShort }">8자 이상 입력해주세요.</small>
        </div>
        <div class="field">
          <label for="confirmPassword">새 비밀번호 확인</label>
          <input id="confirmPassword" :type="showPw ? 'text' : 'password'" v-model="pwForm.confirmPassword" autocomplete="new-password" :class="{ invalid: pwMismatch }">
          <small v-if="pwMismatch" class="warn">비밀번호가 일치하지 않습니다.</small>
        </div>
      </div>

      <label class="check">
        <input type="checkbox" v-model="showPw">
        비밀번호 표시
      </label>

      <div class="card-footer">
        <p v-if="pwNotice" class="notice" :class="pwNotice.type" role="status">{{ pwNotice.text }}</p>
        <button type="submit" class="btn btn-primary" :disabled="pwSaving">
          <i class="fas" :class="pwSaving ? 'fa-spinner fa-spin' : 'fa-key'"></i>
          비밀번호 변경
        </button>
      </div>
    </form>

    <!-- 3. 위험 구역 -->
    <section class="card danger">
      <div class="card-header">
        <h2><i class="fas fa-exclamation-triangle"></i> 위험 구역</h2>
        <p>아래 작업은 되돌릴 수 없습니다. 신중하게 진행해주세요.</p>
      </div>

      <div class="danger-item">
        <div>
          <div class="danger-title">회원 탈퇴</div>
          <div class="danger-desc">탈퇴하면 이 계정으로 다시 로그인할 수 없습니다.</div>
        </div>
        <button v-if="!withdrawOpen" type="button" class="btn-danger-outline" @click="withdrawOpen = true">
          회원 탈퇴
        </button>
      </div>

      <form v-if="withdrawOpen" class="withdraw-form" @submit.prevent="withdraw">
        <div class="field">
          <label for="withdrawPassword">본인 확인을 위해 비밀번호를 입력해주세요.</label>
          <input id="withdrawPassword" type="password" v-model="withdrawPassword" autocomplete="current-password">
        </div>
        <label class="check">
          <input type="checkbox" v-model="withdrawAgree">
          탈퇴 후에는 계정을 복구할 수 없다는 점을 확인했습니다.
        </label>
        <p v-if="withdrawNotice" class="notice" :class="withdrawNotice.type" role="status">{{ withdrawNotice.text }}</p>
        <div class="withdraw-actions">
          <button type="button" class="btn btn-outline" @click="cancelWithdraw">취소</button>
          <button type="submit" class="btn btn-danger" :disabled="withdrawing || !withdrawAgree">
            <i v-if="withdrawing" class="fas fa-spinner fa-spin"></i>
            탈퇴하기
          </button>
        </div>
      </form>
    </section>
  </div>
</template>

<style scoped>
.settings {
  max-width: 52rem;
}

.card {
  background-color: #1f2937;
  border: 1px solid #374151;
  border-radius: 0.75rem;
  padding: 1.5rem;
  margin-bottom: 1.5rem;
  transition: opacity 0.15s;
}

.card.is-loading {
  opacity: 0.5;
  pointer-events: none;
}

.card-header {
  margin-bottom: 1.25rem;
  padding-bottom: 1rem;
  border-bottom: 1px solid #374151;
}

.card-header h2 {
  margin: 0 0 0.25rem;
  font-size: 1.15rem;
  font-weight: 600;
  color: #f9fafb;
}

.card-header p {
  margin: 0;
  font-size: 0.85rem;
  color: #9ca3af;
}

.grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 1rem 1.25rem;
}

.field {
  display: flex;
  flex-direction: column;
  gap: 0.4rem;
}

.field.full {
  grid-column: 1 / -1;
}

.field label {
  font-size: 0.875rem;
  font-weight: 500;
  color: #e5e7eb;
}

.required {
  color: #f87171;
}

.field input {
  width: 100%;
  box-sizing: border-box;
  padding: 0.7rem 0.8rem;
  background-color: #111827;
  border: 1px solid #374151;
  border-radius: 0.5rem;
  color: #f9fafb;
  font-size: 0.9rem;
  transition: border-color 0.15s, box-shadow 0.15s;
}

.field input:focus {
  outline: none;
  border-color: #3b82f6;
  box-shadow: 0 0 0 3px rgba(59, 130, 246, 0.2);
}

.field input:disabled {
  color: #9ca3af;
  background-color: #1a2230;
  cursor: not-allowed;
}

.field input.invalid {
  border-color: #f87171;
}

.field small {
  font-size: 0.75rem;
  color: #6b7280;
}

.field small.warn {
  color: #f87171;
}

.check {
  display: inline-flex;
  align-items: center;
  gap: 0.5rem;
  margin-top: 1rem;
  font-size: 0.85rem;
  color: #d1d5db;
  cursor: pointer;
}

.card-footer {
  display: flex;
  align-items: center;
  justify-content: flex-end;
  gap: 1rem;
  margin-top: 1.25rem;
}

.card-footer .btn,
.withdraw-actions .btn {
  display: inline-flex;
  align-items: center;
  gap: 0.4rem;
}

.btn:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

.notice {
  margin: 0;
  margin-right: auto;
  font-size: 0.85rem;
}

.notice.success {
  color: #34d399;
}

.notice.error {
  color: #f87171;
}

/* ---------- 위험 구역 ---------- */
.card.danger {
  border-color: rgba(220, 38, 38, 0.45);
}

.card.danger .card-header h2 {
  color: #f87171;
}

.danger-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 1rem;
}

.danger-title {
  font-weight: 600;
  color: #f9fafb;
}

.danger-desc {
  font-size: 0.85rem;
  color: #9ca3af;
  margin-top: 0.2rem;
}

.btn-danger-outline {
  flex-shrink: 0;
  padding: 0.6rem 1.1rem;
  border-radius: 0.375rem;
  border: 1px solid #dc2626;
  background: transparent;
  color: #f87171;
  font-weight: 500;
  cursor: pointer;
  transition: background-color 0.15s, color 0.15s;
}

.btn-danger-outline:hover {
  background-color: #dc2626;
  color: #fff;
}

.withdraw-form {
  margin-top: 1.25rem;
  padding: 1.25rem;
  border-radius: 0.5rem;
  background-color: rgba(220, 38, 38, 0.06);
  border: 1px dashed rgba(220, 38, 38, 0.4);
}

.withdraw-form .notice {
  margin-top: 0.75rem;
}

.withdraw-actions {
  display: flex;
  justify-content: flex-end;
  gap: 0.5rem;
  margin-top: 1rem;
}

@media (max-width: 640px) {
  .grid {
    grid-template-columns: 1fr;
  }
  .danger-item {
    flex-direction: column;
    align-items: flex-start;
  }
  .card-footer {
    flex-direction: column;
    align-items: stretch;
  }
  .card-footer .btn {
    justify-content: center;
  }
}
</style>

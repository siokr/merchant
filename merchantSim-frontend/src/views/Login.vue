<template>
  <div class="login-container">
    <div class="login-overlay"></div>

    <!-- Decorative elements -->
    <div class="deco-line top-left"></div>
    <div class="deco-line bottom-right"></div>

    <div class="login-card">
      <div class="seal-mark">
        <span class="seal-char">商</span>
      </div>

      <h1 class="title-display">旅行商人</h1>
      <p class="subtitle">从一千金币开始的丝路传奇</p>

      <van-form @submit="onSubmit" class="login-form">
        <van-cell-group inset class="input-group">
          <van-field
            v-model="username"
            name="username"
            label="商号"
            placeholder="输入您的商号"
            :rules="[{ required: true, message: '请填写商号' }]"
            left-icon="shop-o"
          />
          <van-field
            v-model="password"
            type="password"
            name="password"
            label="密匙"
            placeholder="输入密码"
            :rules="[{ required: true, message: '请填写密码' }]"
            left-icon="lock"
          />
        </van-cell-group>

        <div class="form-actions">
          <van-button round block native-type="submit" class="btn-enter">
            <span class="btn-text">进入游戏</span>
          </van-button>
          <router-link to="/register" class="register-link">
            尚无商号？创建角色
          </router-link>
        </div>
      </van-form>
    </div>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { showToast, showSuccessToast } from 'vant'
import { loginApi } from '../util/request.js'
import { setSession } from '../util/auth'
import { playerStore } from '../store/playerStore'

const router = useRouter()
const username = ref('')
const password = ref('')

const onSubmit = async () => {
  try {
    const res = await loginApi({ username: username.value, password: password.value })
    if (res && res.success && res.data && res.data.token) {
      setSession(res.data)
      showSuccessToast('欢迎回来，老板！')
      playerStore.id = res.data.user.id
      playerStore.username = res.data.user.username
      playerStore.avatar = res.data.user.avatar
      router.push('/home')
    } else {
      showToast((res && res.msg) || '账号或密码错误')
    }
  } catch (error) {
    showToast('登录服务异常')
  }
}
</script>

<style scoped>
.login-container {
  min-height: 100vh;
  display: flex;
  justify-content: center;
  align-items: center;
  background:
    radial-gradient(ellipse at 20% 50%, rgba(201, 168, 76, 0.12) 0%, transparent 50%),
    radial-gradient(ellipse at 80% 20%, rgba(91, 140, 90, 0.08) 0%, transparent 50%),
    linear-gradient(180deg, #f5efe0 0%, #ede4cc 50%, #e0d4b4 100%);
  position: relative;
  overflow: hidden;
}

.login-overlay {
  position: absolute; inset: 0;
  background-image: url('../assets/bgday.png');
  background-size: cover;
  background-position: center;
  opacity: 0.15;
  mix-blend-mode: multiply;
}

.deco-line {
  position: absolute;
  width: 120px;
  height: 1px;
  background: linear-gradient(90deg, transparent, var(--gold), transparent);
  opacity: 0.4;
}
.deco-line.top-left  { top: 60px; left: 40px; transform: rotate(-30deg); }
.deco-line.bottom-right { bottom: 80px; right: 40px; transform: rotate(-30deg); }

.login-card {
  position: relative;
  z-index: 1;
  width: 88%;
  max-width: 380px;
  background: rgba(255, 252, 245, 0.92);
  backdrop-filter: blur(12px);
  border-radius: var(--radius-lg);
  padding: 40px 24px 32px;
  box-shadow: 0 8px 40px rgba(44, 36, 32, 0.12),
              0 2px 8px rgba(44, 36, 32, 0.06);
  border: 1px solid rgba(201, 168, 76, 0.2);
  text-align: center;
}

.seal-mark {
  width: 64px; height: 64px;
  margin: 0 auto 16px;
  border: 3px solid var(--cinnabar);
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  background: rgba(196, 75, 60, 0.04);
}
.seal-char {
  font-family: var(--font-display);
  font-size: 32px;
  font-weight: 900;
  color: var(--cinnabar);
  line-height: 1;
}

.title-display {
  font-family: var(--font-display);
  font-size: 28px;
  font-weight: 700;
  color: var(--ink-900);
  margin: 0 0 4px;
  letter-spacing: 4px;
}

.subtitle {
  font-size: 13px;
  color: var(--ink-600);
  margin: 0 0 28px;
  font-family: var(--font-display);
}

.login-form {
  text-align: left;
}

.input-group {
  margin-bottom: 20px;
}
.input-group :deep(.van-cell) {
  background: rgba(245, 239, 224, 0.6);
  border-radius: var(--radius-sm);
  margin-bottom: 1px;
}
.input-group :deep(.van-cell-group--inset) {
  margin: 0;
}
.input-group :deep(.van-field__label) {
  font-family: var(--font-display);
  color: var(--ink-700);
  width: 52px;
}

.form-actions {
  padding: 0 4px;
}

.btn-enter {
  height: 48px;
  background: linear-gradient(135deg, var(--gold-dark), #6b4f0e) !important;
  border: none !important;
  box-shadow: 0 4px 14px rgba(139, 105, 20, 0.25);
  transition: transform 0.2s, box-shadow 0.2s;
}
.btn-enter:active {
  transform: scale(0.97);
  box-shadow: 0 2px 6px rgba(139, 105, 20, 0.2);
}
.btn-text {
  font-family: var(--font-display);
  font-size: 16px;
  font-weight: 600;
  letter-spacing: 3px;
}

.register-link {
  display: block;
  text-align: center;
  margin-top: 16px;
  font-size: 13px;
  color: var(--ink-600);
  text-decoration: none;
  transition: color 0.2s;
}
.register-link:hover {
  color: var(--gold-dark);
}
</style>

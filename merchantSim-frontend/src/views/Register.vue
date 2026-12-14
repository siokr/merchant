<template>
  <div class="register-container">
    <div class="register-card">
      <h1 class="title-display">创建商队</h1>
      <p class="subtitle">分配你的初始属性 <span class="point-cap">(体力+运气 &le; 20)</span></p>

      <van-form @submit="onSubmit">
        <div class="avatar-section">
          <van-uploader v-model="fileList" :max-count="1" preview-size="72px">
            <div class="avatar-placeholder">
              <van-icon name="photograph" size="22" color="#a09888" />
            </div>
          </van-uploader>
          <span class="avatar-hint">商队徽记</span>
        </div>

        <van-cell-group inset class="input-group">
          <van-field v-model="form.username" name="username" label="商号"
            placeholder="给商队起个名"
            :rules="[{ required: true, message: '请填写商号' }]" />
          <van-field v-model="form.password" type="password" name="password"
            label="密匙" placeholder="设置密码"
            :rules="[{ required: true, message: '请填写密码' }]" />
          <van-field v-model="form.signature" name="signature" label="格言"
            placeholder="写一句经商格言" />
        </van-cell-group>

        <div class="stats-box">
          <div class="stat-item">
            <div class="stat-header">
              <span class="stat-label">体力</span>
              <span class="stat-value">{{ form.stamina }}</span>
            </div>
            <van-stepper v-model="form.stamina" :min="1" :max="19"
              theme="round" button-size="22" />
            <p class="stat-desc">决定你能连续行走多远</p>
          </div>

          <div class="stat-divider"></div>

          <div class="stat-item">
            <div class="stat-header">
              <span class="stat-label">运气</span>
              <span class="stat-value">{{ form.luck }}</span>
            </div>
            <van-stepper v-model="form.luck" :min="1" :max="19"
              theme="round" button-size="22" />
            <p class="stat-desc">影响旅途中遇到好事还是坏事</p>
          </div>

          <div class="point-meter" :class="{ over: totalPoints > 20 }">
            <div class="meter-bar">
              <div class="meter-fill" :style="{ width: (totalPoints / 20 * 100) + '%' }"></div>
            </div>
            <span class="meter-text">{{ totalPoints }} / 20</span>
          </div>
        </div>

        <div class="form-actions">
          <van-button round block native-type="submit" class="btn-submit"
            :disabled="totalPoints > 20">
            <span class="btn-text">注册并开始经商</span>
          </van-button>
          <van-button round block plain class="btn-login" to="/login">
            已有账号？去登录
          </van-button>
        </div>
      </van-form>
    </div>
  </div>
</template>

<script setup>
import { reactive, computed, ref } from 'vue'
import { useRouter } from 'vue-router'
import { showToast, showSuccessToast } from 'vant'
import { registerApi } from '../util/request.js'
import { setSession } from '../util/auth'
import { playerStore } from '../store/playerStore'

const router = useRouter()
const fileList = ref([])

const form = reactive({
  username: '', password: '', signature: '',
  stamina: 10, luck: 10
})

const totalPoints = computed(() => form.stamina + form.luck)

const onSubmit = async () => {
  if (totalPoints.value > 20) {
    showToast('属性点分配不合理，请重新调整！')
    return
  }
  const formData = new FormData()
  formData.append('username', form.username)
  formData.append('password', form.password)
  formData.append('signature', form.signature || '诚信走天下')
  formData.append('stamina', form.stamina)
  formData.append('luck', form.luck)
  if (fileList.value.length > 0) {
    formData.append('avatar', fileList.value[0].file)
  }
  try {
    const res = await registerApi(formData)
    if (res && res.success && res.data && res.data.token) {
      // 注册成功即登录，少一次手动输入
      setSession(res.data)
      playerStore.id = res.data.user.id
      playerStore.username = res.data.user.username
      playerStore.avatar = res.data.user.avatar
      showSuccessToast('注册成功，欢迎上路！')
      router.push('/home')
    } else {
      showToast((res && res.msg) || '注册失败')
    }
  } catch (err) {
    showToast('注册服务出错')
  }
}
</script>

<style scoped>
.register-container {
  min-height: 100vh;
  background: linear-gradient(180deg, #f5efe0 0%, #ede4cc 100%);
  display: flex;
  justify-content: center;
  padding: 32px 0 60px;
}

.register-card {
  width: 90%;
  max-width: 400px;
  background: rgba(255, 252, 245, 0.88);
  border-radius: var(--radius-lg);
  padding: 36px 20px 28px;
  box-shadow: var(--shadow-lg);
  border: 1px solid rgba(201, 168, 76, 0.15);
  text-align: center;
}

.title-display {
  font-family: var(--font-display);
  font-size: 26px;
  font-weight: 700;
  color: var(--ink-900);
  margin: 0 0 4px;
  letter-spacing: 3px;
}

.subtitle {
  font-size: 13px;
  color: var(--ink-600);
  margin: 0 0 24px;
}
.point-cap {
  color: var(--cinnabar);
  font-weight: 600;
}

.avatar-section {
  display: flex;
  flex-direction: column;
  align-items: center;
  margin-bottom: 18px;
  gap: 6px;
}
.avatar-placeholder {
  width: 72px; height: 72px;
  border-radius: 50%;
  border: 2px dashed var(--ink-200);
  display: flex;
  align-items: center;
  justify-content: center;
  background: rgba(245, 239, 224, 0.6);
}
.avatar-hint {
  font-size: 11px;
  color: var(--ink-400);
}

.input-group {
  margin-bottom: 16px;
}

.stats-box {
  background: rgba(245, 239, 224, 0.5);
  border-radius: var(--radius-md);
  padding: 18px 16px;
  margin-bottom: 20px;
  border: 1px solid var(--border-light);
}
.stat-item {
  text-align: left;
}
.stat-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 4px;
}
.stat-label {
  font-family: var(--font-display);
  font-size: 15px;
  color: var(--ink-800);
}
.stat-value {
  font-size: 18px;
  font-weight: 700;
  color: var(--gold-dark);
}
.stat-desc {
  font-size: 12px;
  color: var(--ink-400);
  margin: 6px 0 2px;
}
.stat-divider {
  height: 1px;
  background: var(--border-light);
  margin: 14px 0;
}

.point-meter {
  margin-top: 16px;
  text-align: center;
}
.meter-bar {
  height: 6px;
  background: var(--ink-200);
  border-radius: 3px;
  overflow: hidden;
  margin-bottom: 4px;
}
.meter-fill {
  height: 100%;
  background: var(--jade);
  border-radius: 3px;
  transition: width 0.3s ease;
}
.point-meter.over .meter-fill {
  background: var(--cinnabar);
}
.meter-text {
  font-size: 12px;
  color: var(--ink-600);
  font-weight: 600;
}
.point-meter.over .meter-text {
  color: var(--cinnabar);
}

.form-actions {
  padding: 0 4px;
}
.btn-submit {
  height: 48px;
  background: linear-gradient(135deg, var(--gold-dark), #6b4f0e) !important;
  border: none !important;
  box-shadow: 0 4px 14px rgba(139, 105, 20, 0.25);
}
.btn-text {
  font-family: var(--font-display);
  font-size: 16px;
  font-weight: 600;
  letter-spacing: 2px;
}
.btn-login {
  margin-top: 12px;
  color: var(--ink-600) !important;
  border-color: var(--ink-200) !important;
}
</style>

<script setup lang="ts">
import { onBeforeUnmount, onMounted, ref, type Ref } from 'vue'

const props = withDefaults(
  defineProps<{
    focusTarget?: 'username' | 'password' | null
    isPeekingPassword?: boolean
    loginMood?: 'idle' | 'success' | 'error'
  }>(),
  {
    focusTarget: null,
    isPeekingPassword: false,
    loginMood: 'idle',
  },
)

const stageRef = ref<HTMLElement | null>(null)
const isPurpleBlinking = ref(false)
const isBlackBlinking = ref(false)
const blinkTimers = new Set<ReturnType<typeof window.setTimeout>>()

function clamp(value: number, min: number, max: number) {
  return Math.min(max, Math.max(min, value))
}

function setLook(x: number, y: number) {
  const stage = stageRef.value
  if (!stage) return
  stage.style.setProperty('--eye-x', `${x * 8}px`)
  stage.style.setProperty('--eye-y', `${y * 6}px`)
  stage.style.setProperty('--pupil-x', `${x * 3.5}px`)
  stage.style.setProperty('--pupil-y', `${y * 3}px`)
  stage.style.setProperty('--dot-look-x', `${x * 5}px`)
  stage.style.setProperty('--dot-look-y', `${y * 4}px`)
  stage.style.setProperty('--body-x', `${x * 18}px`)
  stage.style.setProperty('--body-y', `${y * 14}px`)
  stage.style.setProperty('--body-tilt', `${x * 2.4}deg`)
  stage.style.setProperty('--purple-x', `${x * 18}px`)
  stage.style.setProperty('--purple-y', `${y * 11.5}px`)
  stage.style.setProperty('--purple-tilt', `${x * 2.4}deg`)
  stage.style.setProperty('--black-x', `${x * 13}px`)
  stage.style.setProperty('--black-y', `${y * 9.5}px`)
  stage.style.setProperty('--black-tilt', `${x * 1.7}deg`)
  stage.style.setProperty('--orange-x', `${x * 6.5}px`)
  stage.style.setProperty('--orange-y', `${y * 6}px`)
  stage.style.setProperty('--orange-tilt', `${x * 0.5}deg`)
  stage.style.setProperty('--yellow-x', `${x * 11}px`)
  stage.style.setProperty('--yellow-y', `${y * 8}px`)
  stage.style.setProperty('--yellow-tilt', `${x * 1.1}deg`)
}

function handlePointerMove(event: PointerEvent) {
  const width = window.innerWidth || document.documentElement.clientWidth || 1
  const height = window.innerHeight || document.documentElement.clientHeight || 1
  const x = clamp((event.clientX - width / 2) / (width / 2), -1, 1)
  const y = clamp((event.clientY - height / 2) / (height / 2), -1, 1)

  setLook(x, y)
}

function resetLook() {
  setLook(0, 0)
}

function randomBetween(min: number, max: number) {
  return Math.round(min + Math.random() * (max - min))
}

function prefersReducedMotion() {
  return window.matchMedia?.('(prefers-reduced-motion: reduce)').matches ?? false
}

function setManagedTimeout(callback: () => void, delay: number) {
  const timer = window.setTimeout(() => {
    blinkTimers.delete(timer)
    callback()
  }, delay)
  blinkTimers.add(timer)
}

function scheduleBlink(blinking: Ref<boolean>, initialOffset = 0) {
  setManagedTimeout(() => {
    blinking.value = true
    setManagedTimeout(() => {
      blinking.value = false
      scheduleBlink(blinking)
    }, randomBetween(80, 110))
  }, randomBetween(2400, 6200) + initialOffset)
}

function clearBlinkTimers() {
  blinkTimers.forEach((timer) => window.clearTimeout(timer))
  blinkTimers.clear()
}

onMounted(() => {
  window.addEventListener('pointermove', handlePointerMove)
  window.addEventListener('pointerleave', resetLook)
  window.addEventListener('blur', resetLook)
  if (!prefersReducedMotion()) {
    scheduleBlink(isPurpleBlinking)
    scheduleBlink(isBlackBlinking, randomBetween(350, 1100))
  }
})

onBeforeUnmount(() => {
  window.removeEventListener('pointermove', handlePointerMove)
  window.removeEventListener('pointerleave', resetLook)
  window.removeEventListener('blur', resetLook)
  clearBlinkTimers()
})
</script>

<template>
  <div
    ref="stageRef"
    class="login-character-stage"
    :class="{
      'is-username-focus': props.focusTarget === 'username',
      'is-password-focus': props.focusTarget === 'password',
      'is-peeking-password': props.isPeekingPassword,
      'is-login-success': props.loginMood === 'success',
      'is-login-error': props.loginMood === 'error',
    }"
    data-test="login-character-stage"
    aria-hidden="true"
  >
    <div class="login-character-stage__halo" />
    <div
      class="login-character login-character--purple"
      :class="{
        'is-blinking': isPurpleBlinking,
        'is-shielding': props.isPeekingPassword,
        'is-celebrating': props.loginMood === 'success',
        'is-worried': props.loginMood === 'error',
      }"
    >
      <div class="login-character__float">
        <div class="login-character__eyes">
          <span class="login-character__eye"><span class="login-character__pupil" /></span>
          <span class="login-character__eye"><span class="login-character__pupil" /></span>
        </div>
        <span class="login-character__mouth" />
      </div>
    </div>
    <div
      class="login-character login-character--black"
      :class="{
        'is-blinking': isBlackBlinking,
        'is-shielding': props.isPeekingPassword,
        'is-celebrating': props.loginMood === 'success',
        'is-worried': props.loginMood === 'error',
      }"
    >
      <div class="login-character__float">
        <div class="login-character__eyes">
          <span class="login-character__eye"><span class="login-character__pupil" /></span>
          <span class="login-character__eye"><span class="login-character__pupil" /></span>
        </div>
        <span class="login-character__mouth" />
      </div>
    </div>
    <div
      class="login-character login-character--orange"
      :class="{
        'is-peeking': props.isPeekingPassword,
        'is-celebrating': props.loginMood === 'success',
        'is-worried': props.loginMood === 'error',
      }"
    >
      <div class="login-character__float">
        <div class="login-character__dot-eyes">
          <span />
          <span />
        </div>
        <span class="login-character__mouth" />
      </div>
    </div>
    <div
      class="login-character login-character--yellow"
      :class="{
        'is-shielding': props.isPeekingPassword,
        'is-celebrating': props.loginMood === 'success',
        'is-worried': props.loginMood === 'error',
      }"
    >
      <div class="login-character__float">
        <div class="login-character__dot-eyes">
          <span />
          <span />
        </div>
        <span class="login-character__mouth" />
      </div>
    </div>
    <span class="login-character-stage__floor" />
  </div>
</template>

<script setup lang="ts">
import { ArrowRight, BellRing, GraduationCap } from '@lucide/vue'
import { computed } from 'vue'

const props = defineProps<{
  role: 'teacher' | 'student'
  eyebrow: string
  title: string
  description: string
  actionLabel: string
}>()

defineEmits<{
  action: []
}>()

const roleIcon = computed(() => (props.role === 'teacher' ? GraduationCap : BellRing))
</script>

<template>
  <section
    class="aurora-portal"
    :class="`aurora-portal--${role}`"
    data-testid="role-aurora-portal"
  >
    <div class="aurora-portal__atmosphere" aria-hidden="true">
      <span class="aurora-portal__ribbon aurora-portal__ribbon--one" />
      <span class="aurora-portal__ribbon aurora-portal__ribbon--two" />
      <span class="aurora-portal__orb aurora-portal__orb--left" />
      <span class="aurora-portal__orb aurora-portal__orb--right" />
      <span class="aurora-portal__grid" />
    </div>

    <div class="aurora-portal__content">
      <span class="aurora-portal__eyebrow">
        <component :is="roleIcon" :size="16" :stroke-width="1.8" />
        {{ eyebrow }}
      </span>
      <h2>{{ title }}</h2>
      <p>{{ description }}</p>
      <button type="button" class="aurora-portal__action" @click="$emit('action')">
        <span>{{ actionLabel }}</span>
        <ArrowRight :size="18" />
      </button>
    </div>

    <div class="aurora-portal__signal" aria-hidden="true">
      <i />
      <span>SMART LAB · LIVE</span>
    </div>
  </section>
</template>

<style scoped>
.aurora-portal {
  --portal-ink: #102d26;
  --portal-accent: #1f7358;
  --portal-glow-a: rgba(59, 130, 246, 0.42);
  --portal-glow-b: rgba(45, 212, 191, 0.38);
  --portal-glow-c: rgba(129, 140, 248, 0.34);
  position: relative;
  display: grid;
  min-height: clamp(360px, 52vh, 520px);
  place-items: center;
  overflow: hidden;
  isolation: isolate;
  border: 1px solid rgba(31, 115, 88, 0.14);
  border-radius: 26px;
  background: #f8fbfa;
  box-shadow: 0 24px 70px rgba(18, 63, 50, 0.1);
}

.aurora-portal--student {
  --portal-accent: #136f7a;
  --portal-glow-a: rgba(14, 165, 233, 0.42);
  --portal-glow-b: rgba(45, 212, 191, 0.4);
  --portal-glow-c: rgba(56, 189, 248, 0.3);
}

.aurora-portal__atmosphere,
.aurora-portal__grid,
.aurora-portal__ribbon {
  position: absolute;
  inset: 0;
}

.aurora-portal__atmosphere {
  z-index: -1;
  overflow: hidden;
  background:
    linear-gradient(105deg, rgba(255, 255, 255, 0.95) 4%, rgba(245, 250, 248, 0.74) 48%, rgba(255, 255, 255, 0.9) 92%),
    #f8fbfa;
}

.aurora-portal__ribbon {
  inset: -38% -25%;
  filter: blur(24px) saturate(125%);
  will-change: transform, background-position;
}

.aurora-portal__ribbon--one {
  opacity: 0.82;
  background: repeating-linear-gradient(
    104deg,
    transparent 0 8%,
    var(--portal-glow-a) 12% 18%,
    transparent 23% 31%,
    var(--portal-glow-b) 36% 44%,
    transparent 50% 58%,
    var(--portal-glow-c) 64% 72%,
    transparent 78% 100%
  );
  background-size: 220% 180%;
  transform: rotate(-8deg) scale(1.12);
  animation: aurora-drift 18s linear infinite;
  mask-image: radial-gradient(ellipse at 72% 18%, #000 8%, transparent 68%);
}

.aurora-portal__ribbon--two {
  opacity: 0.5;
  background: repeating-linear-gradient(
    92deg,
    transparent 0 14%,
    var(--portal-glow-b) 20% 29%,
    transparent 36% 54%,
    var(--portal-glow-a) 61% 68%,
    transparent 76% 100%
  );
  background-size: 180% 140%;
  transform: rotate(9deg) scale(1.18);
  animation: aurora-drift-reverse 24s linear infinite;
  mask-image: radial-gradient(ellipse at 24% 72%, #000 4%, transparent 70%);
}

.aurora-portal__orb {
  position: absolute;
  width: 240px;
  height: 240px;
  border-radius: 50%;
  filter: blur(45px);
  opacity: 0.2;
}

.aurora-portal__orb--left {
  bottom: -120px;
  left: -50px;
  background: #34d399;
}

.aurora-portal__orb--right {
  top: -140px;
  right: -20px;
  background: #60a5fa;
}

.aurora-portal__grid {
  opacity: 0.18;
  background-image:
    linear-gradient(rgba(18, 72, 57, 0.1) 1px, transparent 1px),
    linear-gradient(90deg, rgba(18, 72, 57, 0.1) 1px, transparent 1px);
  background-size: 52px 52px;
  mask-image: linear-gradient(to bottom, transparent, #000 48%, transparent);
}

.aurora-portal__content {
  display: flex;
  align-items: center;
  flex-direction: column;
  max-width: 840px;
  padding: 58px 32px;
  text-align: center;
  animation: portal-arrival 0.8s cubic-bezier(0.22, 1, 0.36, 1) both;
}

.aurora-portal__eyebrow {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 20px;
  padding: 7px 12px;
  border: 1px solid rgba(28, 110, 83, 0.16);
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.68);
  color: var(--portal-accent);
  font-size: 11px;
  font-weight: 800;
  letter-spacing: 0.13em;
  backdrop-filter: blur(12px);
}

.aurora-portal h2 {
  max-width: 760px;
  margin: 0;
  color: var(--portal-ink);
  font: 800 clamp(34px, 5vw, 64px) / 1.08 Georgia, 'Noto Serif SC', serif;
  letter-spacing: -0.045em;
  text-wrap: balance;
}

.aurora-portal p {
  max-width: 650px;
  margin: 22px 0 30px;
  color: #61766f;
  font-size: clamp(15px, 1.7vw, 20px);
  font-weight: 400;
  line-height: 1.75;
  text-wrap: balance;
}

.aurora-portal__action {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 10px;
  min-height: 48px;
  padding: 0 22px;
  border: 0;
  border-radius: 999px;
  background: #102d26;
  box-shadow: 0 13px 28px rgba(16, 45, 38, 0.22);
  color: #f4fffb;
  cursor: pointer;
  font: inherit;
  font-size: 14px;
  font-weight: 750;
  transition: transform 180ms ease, box-shadow 180ms ease, background 180ms ease;
}

.aurora-portal__action:hover {
  background: var(--portal-accent);
  box-shadow: 0 16px 34px rgba(16, 45, 38, 0.26);
  transform: translateY(-2px);
}

.aurora-portal__action:focus-visible {
  outline: 3px solid rgba(45, 212, 191, 0.35);
  outline-offset: 4px;
}

.aurora-portal__action svg {
  transition: transform 180ms ease;
}

.aurora-portal__action:hover svg {
  transform: translateX(3px);
}

.aurora-portal__signal {
  position: absolute;
  right: 22px;
  bottom: 18px;
  display: flex;
  align-items: center;
  gap: 7px;
  color: rgba(32, 77, 64, 0.58);
  font-size: 9px;
  font-weight: 800;
  letter-spacing: 0.16em;
}

.aurora-portal__signal i {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: #25a574;
  box-shadow: 0 0 0 5px rgba(37, 165, 116, 0.1);
}

@keyframes aurora-drift {
  from { background-position: 0% 50%; }
  to { background-position: 220% 50%; }
}

@keyframes aurora-drift-reverse {
  from { background-position: 180% 50%; }
  to { background-position: -40% 50%; }
}

@keyframes portal-arrival {
  from { opacity: 0; transform: translateY(28px); }
  to { opacity: 1; transform: translateY(0); }
}

@media (max-width: 680px) {
  .aurora-portal {
    min-height: 410px;
    border-radius: 22px;
  }

  .aurora-portal__content {
    padding: 52px 20px 68px;
  }

  .aurora-portal h2 {
    font-size: clamp(31px, 10vw, 43px);
  }

  .aurora-portal p {
    margin: 18px 0 26px;
    font-size: 15px;
  }

  .aurora-portal__signal {
    right: 50%;
    transform: translateX(50%);
  }
}

@media (prefers-reduced-motion: reduce) {
  .aurora-portal__ribbon,
  .aurora-portal__content {
    animation: none;
  }

  .aurora-portal__action,
  .aurora-portal__action svg {
    transition: none;
  }
}
</style>

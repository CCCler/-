<script setup lang="ts">
import { BellRing, ShieldCheck } from '@lucide/vue'
import ImportantNoticePanel from '../components/workbench/ImportantNoticePanel.vue'
</script>

<template>
  <main class="important-notices-page">
    <header class="important-notices-page__hero">
      <div class="important-notices-page__identity">
        <span><BellRing :size="21" :stroke-width="1.8" /></span>
        <div>
          <p>PERSONAL SIGNAL DESK / 角色业务信号</p>
          <h1>重要通知中心</h1>
          <small>只呈现与你的角色、权限和业务范围有关的信息。</small>
        </div>
      </div>
      <div class="important-notices-page__guard">
        <ShieldCheck :size="17" />
        <span>权限范围已校验</span>
      </div>
    </header>

    <ImportantNoticePanel />
  </main>
</template>

<style scoped>
.important-notices-page {
  display: grid;
  gap: 18px;
}

.important-notices-page__hero {
  position: relative;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 24px;
  overflow: hidden;
  padding: 20px 22px;
  border: 1px solid rgba(24, 91, 70, 0.14);
  border-radius: 20px;
  background:
    linear-gradient(112deg, rgba(249, 253, 251, 0.98), rgba(231, 245, 238, 0.94)),
    radial-gradient(circle at 86% 18%, rgba(45, 142, 106, 0.16), transparent 32%);
  box-shadow: 0 14px 42px rgba(19, 66, 51, 0.07);
}

.important-notices-page__hero::after {
  position: absolute;
  right: -35px;
  bottom: -75px;
  width: 230px;
  height: 145px;
  border: 1px solid rgba(32, 115, 84, 0.14);
  border-radius: 50%;
  content: '';
  transform: rotate(-10deg);
}

.important-notices-page__identity {
  position: relative;
  z-index: 1;
  display: flex;
  align-items: center;
  gap: 14px;
}

.important-notices-page__identity > span {
  display: grid;
  place-items: center;
  flex: 0 0 auto;
  width: 44px;
  height: 44px;
  border-radius: 15px;
  background: #123f33;
  color: #dcf6e9;
  box-shadow: 0 10px 24px rgba(18, 63, 51, 0.2);
}

.important-notices-page__identity p {
  margin: 0 0 4px;
  color: #2d7c60;
  font: 800 9px/1.4 ui-monospace, SFMono-Regular, Consolas, monospace;
  letter-spacing: 0.14em;
}

.important-notices-page__identity h1 {
  margin: 0;
  color: #173f33;
  font: 800 clamp(23px, 2.5vw, 34px) / 1.2 Georgia, 'Noto Serif SC', serif;
  letter-spacing: -0.025em;
}

.important-notices-page__identity small {
  display: block;
  margin-top: 5px;
  color: #70877e;
  font-size: 12px;
}

.important-notices-page__guard {
  position: relative;
  z-index: 1;
  display: flex;
  align-items: center;
  gap: 7px;
  padding: 8px 11px;
  border: 1px solid rgba(31, 119, 87, 0.13);
  border-radius: 999px;
  background: rgba(222, 243, 233, 0.86);
  color: #276d53;
  font-size: 11px;
  font-weight: 700;
}

@media (max-width: 680px) {
  .important-notices-page__hero {
    align-items: flex-start;
    flex-direction: column;
    padding: 17px;
  }
}
</style>

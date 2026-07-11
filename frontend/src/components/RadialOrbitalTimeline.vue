<script lang="ts">
import type { Component } from 'vue'

export type OrbitalStatus = 'completed' | 'in-progress' | 'pending'

export interface OrbitalItem {
  id: number
  title: string
  category: string
  content: string
  icon: Component
  relatedIds: number[]
  status: OrbitalStatus
  energy: number
}
</script>

<script setup lang="ts">
import { computed, markRaw, onBeforeUnmount, onMounted, ref, toRaw } from 'vue'

const props = defineProps<{ items: OrbitalItem[] }>()

const STAGE_SIZE = 600
const CENTER = STAGE_SIZE / 2
const ORBIT_RADIUS = 190
const activeNodeId = ref<number | null>(null)
const hoveredNodeId = ref<number | null>(null)
const rotationAngle = ref(0)
const reduceMotion = ref(false)
const aligning = ref(false)
const targetAngle = ref<number | null>(null)
let animationFrame: number | null = null
let previousTimestamp = 0
let motionQuery: MediaQueryList | null = null
let alignmentStartAngle = 0
let alignmentStartTime: number | null = null

const autoRotate = computed(() => activeNodeId.value === null && !reduceMotion.value)
const nodeCount = computed(() => props.items.length)

const nodeGeometry = computed(() =>
  props.items.map((item, index) => {
    const angle = index * (360 / Math.max(nodeCount.value, 1)) - 90
    const radians = (angle * Math.PI) / 180
    return {
      item,
      angle,
      x: CENTER + Math.cos(radians) * ORBIT_RADIUS,
      y: CENTER + Math.sin(radians) * ORBIT_RADIUS,
    }
  }),
)

const relationshipLines = computed(() => {
  const nodes = new Map(nodeGeometry.value.map((node) => [node.item.id, node]))
  const pairs = new Set<string>()

  return nodeGeometry.value.flatMap((source) =>
    source.item.relatedIds.flatMap((targetId) => {
      const target = nodes.get(targetId)
      if (!target || target.item.id === source.item.id) return []
      const low = Math.min(source.item.id, target.item.id)
      const high = Math.max(source.item.id, target.item.id)
      const key = `${low}-${high}`
      if (pairs.has(key)) return []
      pairs.add(key)
      return [{ key, source, target }]
    }),
  )
})

function energyPercent(energy: number) {
  return Math.min(100, Math.max(0, energy))
}

function normalizeAngle(angle: number) {
  return ((angle % 360) + 360) % 360
}

function shortestAngleDelta(from: number, to: number) {
  return ((to - from + 540) % 360) - 180
}

function iconComponent(item: OrbitalItem) {
  return markRaw(toRaw(item.icon))
}

function toggleNode(id: number) {
  if (activeNodeId.value === id) {
    closeActiveNode()
    return
  }

  const nodeIndex = props.items.findIndex((item) => item.id === id)
  if (nodeIndex === -1) return

  const baseAngle = nodeIndex * (360 / Math.max(nodeCount.value, 1)) - 90
  const normalizedTarget = normalizeAngle(-90 - baseAngle)
  const destination = rotationAngle.value + shortestAngleDelta(rotationAngle.value, normalizedTarget)

  activeNodeId.value = id
  targetAngle.value = destination
  alignmentStartAngle = rotationAngle.value
  alignmentStartTime = null

  if (reduceMotion.value) {
    rotationAngle.value = destination
    aligning.value = false
    return
  }

  aligning.value = true
}

function closeActiveNode() {
  activeNodeId.value = null
  aligning.value = false
  targetAngle.value = null
  alignmentStartTime = null
}

function isRelated(item: OrbitalItem) {
  if (activeNodeId.value === null) return false
  const active = props.items.find((candidate) => candidate.id === activeNodeId.value)
  return Boolean(active?.relatedIds.includes(item.id) || item.relatedIds.includes(activeNodeId.value))
}

function animate(timestamp: number) {
  if (!previousTimestamp) previousTimestamp = timestamp
  const elapsed = Math.min(timestamp - previousTimestamp, 32)
  previousTimestamp = timestamp

  if (aligning.value && targetAngle.value !== null) {
    if (alignmentStartTime === null) alignmentStartTime = timestamp
    const progress = Math.min((timestamp - alignmentStartTime) / 700, 1)
    const easedProgress = 1 - Math.pow(1 - progress, 3)
    rotationAngle.value = alignmentStartAngle + (targetAngle.value - alignmentStartAngle) * easedProgress
    if (progress >= 1) {
      rotationAngle.value = targetAngle.value
      aligning.value = false
    }
  } else if (autoRotate.value) {
    rotationAngle.value = (rotationAngle.value + elapsed * (360 / 58000)) % 360
  }
  animationFrame = window.requestAnimationFrame(animate)
}

function updateMotionPreference(event?: MediaQueryListEvent) {
  reduceMotion.value = event?.matches ?? motionQuery?.matches ?? false
}

onMounted(() => {
  motionQuery = typeof window.matchMedia === 'function'
    ? window.matchMedia('(prefers-reduced-motion: reduce)')
    : null
  updateMotionPreference()
  motionQuery?.addEventListener?.('change', updateMotionPreference)
  animationFrame = window.requestAnimationFrame(animate)
})

onBeforeUnmount(() => {
  if (animationFrame !== null) window.cancelAnimationFrame(animationFrame)
  motionQuery?.removeEventListener?.('change', updateMotionPreference)
})
</script>

<template>
  <section class="orbital-shell" aria-label="智慧实验室运行节点">
    <div class="orbital-heading">
      <div>
        <span class="orbital-kicker">SMART LAB / LIVE OPERATIONS</span>
        <h2>实验室运行星图</h2>
      </div>
      <div class="orbital-legend" aria-label="节点状态图例">
        <span><i class="legend-dot is-completed" />稳定</span>
        <span><i class="legend-dot is-progress" />关注</span>
        <span><i class="legend-dot is-pending" />待处理</span>
      </div>
    </div>

    <div v-if="items.length" class="orbital-viewport">
      <div
        class="orbital-stage"
        data-testid="orbital-stage"
        :data-auto-rotate="String(autoRotate)"
        :data-aligning="String(aligning)"
        :data-rotation-angle="rotationAngle"
        :data-target-angle="targetAngle ?? undefined"
        :style="{ '--rotation': `${rotationAngle}deg` }"
      >
        <button
          class="orbital-background"
          data-testid="orbital-background"
          type="button"
          aria-label="收起活动节点"
          @click="closeActiveNode"
        />

        <div class="orbit-ring orbit-ring--outer" />
        <div class="orbit-ring orbit-ring--middle" />
        <div class="orbit-ring orbit-ring--inner" />
        <div class="orbit-scan" />

        <div
          class="orbital-center"
          data-testid="orbital-center"
          :data-breathing="String(!reduceMotion)"
          aria-hidden="true"
        >
          <span class="center-core" />
          <strong>LAB</strong>
          <small>ONLINE</small>
        </div>

        <div class="rotating-plane">
          <svg class="relation-map" viewBox="0 0 600 600" aria-hidden="true">
            <line
              v-for="line in relationshipLines"
              :key="line.key"
              data-relation-line
              :class="{
                'is-active': activeNodeId === line.source.item.id || activeNodeId === line.target.item.id,
              }"
              :x1="line.source.x"
              :y1="line.source.y"
              :x2="line.target.x"
              :y2="line.target.y"
            />
          </svg>

          <article
            v-for="node in nodeGeometry"
            :key="node.item.id"
            class="orbital-node"
            data-orbit-node
            :data-node-id="node.item.id"
            :data-status="node.item.status"
            :class="{
              'is-active': activeNodeId === node.item.id,
              'is-related': isRelated(node.item),
              'is-dimmed': activeNodeId !== null && activeNodeId !== node.item.id && !isRelated(node.item),
              'is-hovered': hoveredNodeId === node.item.id,
            }"
            :style="{ '--node-x': `${node.x}px`, '--node-y': `${node.y}px`, '--counter-rotation': `${-rotationAngle}deg` }"
          >
            <div class="node-counter-rotation">
              <span class="node-pulse" aria-hidden="true" />
              <button
                class="node-trigger"
                type="button"
                :aria-expanded="activeNodeId === node.item.id"
                :aria-controls="`node-detail-${node.item.id}`"
                @mouseenter="hoveredNodeId = node.item.id"
                @mouseleave="hoveredNodeId = null"
                @focus="hoveredNodeId = node.item.id"
                @blur="hoveredNodeId = null"
                @click.stop="toggleNode(node.item.id)"
              >
                <span class="node-icon"><component :is="iconComponent(node.item)" /></span>
                <span class="node-label">
                  <strong>{{ node.item.title }}</strong>
                  <small>{{ node.item.category }}</small>
                </span>
                <span class="node-energy" data-energy>{{ energyPercent(node.item.energy) }}%</span>
              </button>

              <Transition name="detail-rise">
                <div
                  v-if="activeNodeId === node.item.id"
                  :id="`node-detail-${node.item.id}`"
                  class="node-detail"
                  data-node-detail
                >
                  <div class="detail-topline">
                    <span>{{ node.item.category }}</span>
                    <span class="detail-status">{{ node.item.status }}</span>
                  </div>
                  <h3>{{ node.item.title }}</h3>
                  <p>{{ node.item.content }}</p>
                  <div class="energy-row" data-energy>
                    <span>运行能量</span>
                    <strong>{{ energyPercent(node.item.energy) }}%</strong>
                  </div>
                  <div class="energy-track">
                    <i :style="{ width: `${energyPercent(node.item.energy)}%` }" />
                  </div>
                </div>
              </Transition>
            </div>
          </article>
        </div>
      </div>
    </div>

    <div v-else class="orbital-empty">暂无运行节点</div>
  </section>
</template>

<style scoped>
.orbital-shell {
  --ink: #14201b;
  --muted: #67736d;
  --mint: #23a878;
  --amber: #d58b2d;
  --coral: #dc6554;
  position: relative;
  min-height: 720px;
  overflow: hidden;
  border: 1px solid rgba(42, 79, 65, 0.16);
  border-radius: 28px;
  background:
    radial-gradient(circle at 50% 49%, rgba(75, 173, 132, 0.13), transparent 26%),
    linear-gradient(140deg, rgba(250, 253, 247, 0.98), rgba(238, 245, 238, 0.94));
  box-shadow: 0 28px 70px rgba(42, 67, 55, 0.12);
}

.orbital-shell::before {
  position: absolute;
  inset: 0;
  background-image:
    linear-gradient(rgba(38, 85, 65, 0.035) 1px, transparent 1px),
    linear-gradient(90deg, rgba(38, 85, 65, 0.035) 1px, transparent 1px);
  background-size: 32px 32px;
  content: '';
  mask-image: linear-gradient(to bottom, black, transparent 82%);
  pointer-events: none;
}

.orbital-heading {
  position: relative;
  z-index: 4;
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 24px;
  padding: 28px 32px 0;
}

.orbital-kicker {
  color: #27805f;
  font-size: 11px;
  font-weight: 800;
  letter-spacing: 0.2em;
}

.orbital-heading h2 {
  margin: 7px 0 0;
  color: var(--ink);
  font-family: 'Microsoft YaHei UI', sans-serif;
  font-size: clamp(24px, 3vw, 38px);
  letter-spacing: -0.04em;
}

.orbital-legend {
  display: flex;
  gap: 14px;
  padding-top: 8px;
  color: var(--muted);
  font-size: 12px;
}

.orbital-legend span { display: inline-flex; align-items: center; gap: 6px; }
.legend-dot { width: 7px; height: 7px; border-radius: 50%; }
.legend-dot.is-completed { background: var(--mint); }
.legend-dot.is-progress { background: var(--amber); }
.legend-dot.is-pending { background: var(--coral); }

.orbital-viewport {
  position: relative;
  z-index: 2;
  display: grid;
  min-height: 640px;
  place-items: center;
}

.orbital-stage {
  --stage-scale: 1;
  position: relative;
  width: 600px;
  height: 600px;
  transform: scale(var(--stage-scale));
}

.orbital-background {
  position: absolute;
  z-index: 0;
  inset: 0;
  border: 0;
  background: transparent;
  cursor: default;
}

.orbit-ring {
  position: absolute;
  top: 50%;
  left: 50%;
  border: 1px solid rgba(39, 128, 95, 0.19);
  border-radius: 50%;
  transform: translate(-50%, -50%);
  pointer-events: none;
}

.orbit-ring::after {
  position: absolute;
  top: -4px;
  left: 50%;
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: #55b995;
  box-shadow: 0 0 18px rgba(35, 168, 120, 0.72);
  content: '';
}

.orbit-ring--outer { width: 470px; height: 470px; animation: ring-spin 25s linear infinite; }
.orbit-ring--middle { width: 380px; height: 380px; border-style: dashed; animation: ring-spin 32s linear infinite reverse; }
.orbit-ring--inner { width: 250px; height: 250px; border-color: rgba(39, 128, 95, 0.1); }

.orbit-scan {
  position: absolute;
  top: 50%;
  left: 50%;
  width: 440px;
  height: 440px;
  border-radius: 50%;
  background: conic-gradient(from 0deg, transparent 0 80%, rgba(59, 170, 127, 0.12) 95%, transparent);
  transform: translate(-50%, -50%);
  animation: ring-spin-centered 10s linear infinite;
  pointer-events: none;
}

.orbital-center {
  position: absolute;
  z-index: 2;
  top: 50%;
  left: 50%;
  display: grid;
  width: 112px;
  height: 112px;
  place-content: center;
  border: 1px solid rgba(39, 128, 95, 0.26);
  border-radius: 50%;
  color: var(--ink);
  text-align: center;
  transform: translate(-50%, -50%);
  background: rgba(249, 253, 248, 0.86);
  box-shadow: 0 0 0 12px rgba(35, 168, 120, 0.05), 0 18px 45px rgba(39, 90, 67, 0.14);
  backdrop-filter: blur(10px);
  animation: hub-breathe 2.8s ease-in-out infinite;
}

.orbital-center::before {
  position: absolute;
  inset: -12px;
  border: 1px solid rgba(35, 168, 120, 0.24);
  border-radius: 50%;
  content: '';
  animation: hub-halo 2.8s ease-out infinite;
}

.center-core {
  position: absolute;
  inset: 10px;
  border: 1px dashed rgba(39, 128, 95, 0.23);
  border-radius: 50%;
  animation: core-spin 18s linear infinite;
}

.orbital-center strong { font-size: 23px; letter-spacing: 0.12em; }
.orbital-center small { margin-top: 2px; color: var(--mint); font-size: 9px; font-weight: 800; letter-spacing: 0.24em; }

.rotating-plane {
  position: absolute;
  z-index: 3;
  inset: 0;
  transform: rotate(var(--rotation));
  transition: transform 80ms linear;
}

.relation-map { position: absolute; inset: 0; overflow: visible; pointer-events: none; }
.relation-map line { stroke: rgba(38, 107, 78, 0.2); stroke-width: 1; stroke-dasharray: 4 8; transition: stroke 240ms ease, stroke-width 240ms ease; }
.relation-map line.is-active { stroke: rgba(35, 168, 120, 0.72); stroke-width: 2; }

.orbital-node {
  position: absolute;
  top: var(--node-y);
  left: var(--node-x);
  width: 0;
  height: 0;
  transition: opacity 220ms ease;
}

.node-counter-rotation {
  position: relative;
  width: 1px;
  height: 1px;
  transform: rotate(var(--counter-rotation));
  transition: transform 80ms linear;
}

.node-trigger {
  position: absolute;
  z-index: 3;
  top: 0;
  left: 0;
  display: flex;
  width: 138px;
  min-height: 66px;
  align-items: center;
  gap: 11px;
  border: 1px solid rgba(35, 168, 120, 0.34);
  border-radius: 18px;
  color: var(--ink);
  text-align: left;
  transform: translate(-50%, -50%);
  background: rgba(250, 253, 248, 0.92);
  box-shadow: 0 13px 30px rgba(37, 79, 60, 0.13);
  cursor: pointer;
  backdrop-filter: blur(12px);
  transition: border-color 220ms ease, box-shadow 220ms ease, transform 220ms ease;
}

.orbital-node[data-status='in-progress'] .node-trigger { border-color: rgba(213, 139, 45, 0.58); }
.orbital-node[data-status='pending'] .node-trigger { border-color: rgba(220, 101, 84, 0.48); }
.orbital-node.is-hovered .node-trigger,
.orbital-node.is-active .node-trigger { transform: translate(-50%, -50%) scale(1.07); box-shadow: 0 18px 42px rgba(35, 120, 84, 0.21); }
.orbital-node.is-related .node-trigger { box-shadow: 0 0 0 4px rgba(35, 168, 120, 0.08), 0 13px 30px rgba(37, 79, 60, 0.13); }
.orbital-node.is-dimmed { opacity: 0.38; }

.node-icon {
  display: grid;
  width: 35px;
  height: 35px;
  flex: 0 0 35px;
  margin-left: 11px;
  place-items: center;
  border-radius: 11px;
  color: #fff;
  background: var(--mint);
}

.node-icon :deep(svg) { width: 18px; height: 18px; }
.orbital-node[data-status='in-progress'] .node-icon { background: var(--amber); }
.orbital-node[data-status='pending'] .node-icon { background: var(--coral); }
.node-label { display: grid; min-width: 0; padding-right: 8px; }
.node-label strong { white-space: nowrap; font-size: 14px; }
.node-label small { overflow: hidden; margin-top: 3px; color: var(--muted); font-size: 9px; letter-spacing: 0.08em; text-overflow: ellipsis; }
.node-energy { position: absolute; top: -7px; right: 8px; padding: 2px 6px; border: 2px solid #f7fbf6; border-radius: 999px; color: #fff; background: var(--mint); font-size: 9px; font-weight: 800; }
.orbital-node[data-status='in-progress'] .node-energy { background: var(--amber); }
.orbital-node[data-status='pending'] .node-energy { background: var(--coral); }

.node-pulse {
  position: absolute;
  z-index: 1;
  top: -37px;
  left: -37px;
  width: 74px;
  height: 74px;
  border: 1px solid rgba(35, 168, 120, 0.35);
  border-radius: 50%;
  opacity: 0;
  pointer-events: none;
}

.orbital-node.is-hovered .node-pulse,
.orbital-node.is-active .node-pulse { animation: node-pulse 1.5s ease-out infinite; }

.node-detail {
  position: absolute;
  z-index: 8;
  top: 46px;
  left: 0;
  width: 230px;
  padding: 18px;
  border: 1px solid rgba(35, 168, 120, 0.24);
  border-radius: 18px;
  transform: translateX(-50%);
  background: rgba(251, 253, 249, 0.98);
  box-shadow: 0 22px 55px rgba(36, 68, 53, 0.2);
}

.detail-topline { display: flex; justify-content: space-between; color: #368267; font-size: 9px; font-weight: 800; letter-spacing: 0.12em; text-transform: uppercase; }
.detail-status { color: var(--muted); }
.node-detail h3 { margin: 10px 0 8px; color: var(--ink); font-size: 18px; }
.node-detail p { margin: 0; color: #53605a; font-size: 12px; line-height: 1.72; white-space: pre-line; }
.energy-row { display: flex; justify-content: space-between; margin-top: 14px; color: var(--muted); font-size: 11px; }
.energy-row strong { color: var(--mint); }
.energy-track { height: 4px; margin-top: 6px; overflow: hidden; border-radius: 999px; background: rgba(35, 168, 120, 0.12); }
.energy-track i { display: block; height: 100%; border-radius: inherit; background: linear-gradient(90deg, #68c69f, #1c996d); }

.detail-rise-enter-active,
.detail-rise-leave-active { transition: opacity 180ms ease, transform 180ms ease; }
.detail-rise-enter-from,
.detail-rise-leave-to { opacity: 0; transform: translate(-50%, -8px); }

.orbital-empty { position: relative; z-index: 2; display: grid; min-height: 560px; place-items: center; color: var(--muted); }

@keyframes ring-spin { to { transform: translate(-50%, -50%) rotate(360deg); } }
@keyframes ring-spin-centered { to { transform: translate(-50%, -50%) rotate(360deg); } }
@keyframes core-spin { to { transform: rotate(360deg); } }
@keyframes hub-breathe {
  0%, 100% { transform: translate(-50%, -50%) scale(0.96); box-shadow: 0 0 0 8px rgba(35, 168, 120, 0.04), 0 14px 36px rgba(39, 90, 67, 0.12); }
  50% { transform: translate(-50%, -50%) scale(1.05); box-shadow: 0 0 0 18px rgba(35, 168, 120, 0.09), 0 22px 54px rgba(35, 168, 120, 0.24); }
}
@keyframes hub-halo {
  0% { opacity: 0.7; transform: scale(0.88); }
  70%, 100% { opacity: 0; transform: scale(1.28); }
}
@keyframes node-pulse { from { opacity: 0.75; transform: scale(0.75); } to { opacity: 0; transform: scale(1.45); } }

@media (max-width: 900px) {
  .orbital-stage { --stage-scale: 0.82; }
  .orbital-viewport { min-height: 540px; }
  .orbital-shell { min-height: 640px; }
}

@media (max-width: 640px) {
  .orbital-heading { padding: 22px 22px 0; }
  .orbital-legend { display: none; }
  .orbital-stage { --stage-scale: 0.58; }
  .orbital-viewport { min-height: 420px; }
  .orbital-shell { min-height: 520px; border-radius: 20px; }
  .node-detail { width: 205px; }
}

@media (prefers-reduced-motion: reduce) {
  .orbit-ring,
  .orbit-scan,
  .orbital-center,
  .orbital-center::before,
  .center-core,
  .node-pulse { animation: none !important; }
  .rotating-plane,
  .node-counter-rotation,
  .node-trigger,
  .relation-map line { transition: none; }
}
</style>

<script setup lang="ts">
defineProps<{ label: string; value: string | number; note?: string; tone?: 'green' | 'amber' | 'blue' }>()
</script>

<template><div class="teaching-stat-card" :class="`is-${tone || 'green'}`"><span>{{ label }}</span><strong>{{ value }}</strong><small>{{ note }}</small></div></template>

<style scoped>.teaching-stat-card{padding:18px 20px;border-left:3px solid #24745f;background:#f8fbf9;display:grid;gap:5px}.teaching-stat-card span,.teaching-stat-card small{color:#6b7d76}.teaching-stat-card strong{color:#163f34;font-size:26px}.teaching-stat-card.is-amber{border-color:#c28d38}.teaching-stat-card.is-blue{border-color:#4c7e96}</style>

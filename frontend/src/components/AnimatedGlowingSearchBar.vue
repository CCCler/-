<script setup lang="ts">
import { ref } from 'vue'

defineProps<{
  placeholder?: string
  modelValue?: string
}>()

const emit = defineEmits<{
  (e: 'update:modelValue', value: string): void
  (e: 'search', value: string): void
}>()

const isFocused = ref(false)

function onInput(e: Event) {
  const value = (e.target as HTMLInputElement).value
  emit('update:modelValue', value)
}

function onKeydown(e: KeyboardEvent) {
  if (e.key === 'Enter') {
    emit('search', (e.target as HTMLInputElement).value)
  }
}
</script>

<template>
  <div class="asb-root">
    <div class="asb-wrapper" :class="{ 'asb-wrapper--focused': isFocused }">
      <!-- Main input area -->
      <div class="asb-main">
        <input
          :value="modelValue"
          :placeholder="placeholder ?? 'Search...'"
          type="text"
          name="text"
          class="asb-input"
          @input="onInput"
          @keydown="onKeydown"
          @focus="isFocused = true"
          @blur="isFocused = false"
        />

        <!-- Filter icon button -->
        <div class="asb-filter-icon">
          <svg preserveAspectRatio="none" height="22" width="22" viewBox="4.8 4.56 14.832 15.408" fill="none">
            <path d="M8.16 6.65002H15.83C16.47 6.65002 16.99 7.17002 16.99 7.81002V9.09002C16.99 9.56002 16.7 10.14 16.41 10.43L13.91 12.64C13.56 12.93 13.33 13.51 13.33 13.98V16.48C13.33 16.83 13.1 17.29 12.81 17.47L12 17.98C11.24 18.45 10.2 17.92 10.2 16.99V13.91C10.2 13.5 9.97 12.98 9.73 12.69L7.52 10.36C7.23 10.08 7 9.55002 7 9.20002V7.87002C7 7.17002 7.52 6.65002 8.16 6.65002Z" stroke="#94a3b8" stroke-width="1" stroke-miterlimit="10" stroke-linecap="round" stroke-linejoin="round" />
          </svg>
        </div>

        <!-- Search icon -->
        <div class="asb-search-icon">
          <svg xmlns="http://www.w3.org/2000/svg" width="20" viewBox="0 0 24 24" stroke-width="2" stroke-linejoin="round" stroke-linecap="round" height="20" fill="none">
            <circle cx="11" cy="11" r="8" stroke="#94a3b8" />
            <line x1="21" y1="21" x2="16.65" y2="16.65" stroke="#94a3b8" />
          </svg>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
/* ===== Root ===== */
.asb-root {
  position: relative;
  display: flex;
  align-items: center;
  justify-content: center;
}

/* ===== Wrapper ===== */
.asb-wrapper {
  position: relative;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 10px;
  transition: box-shadow 0.25s ease;
}
.asb-wrapper--focused {
  box-shadow: 0 0 0 2px #409eff;
}

/* ===== Main Input Area ===== */
.asb-main {
  position: relative;
}

.asb-input {
  background: #fff;
  border: 1px solid #dcdfe6;
  width: 301px;
  height: 56px;
  border-radius: 10px;
  color: #303133;
  padding-left: 48px;
  padding-right: 50px;
  font-size: 16px;
  outline: none;
  transition: border-color 0.25s ease;
}
.asb-wrapper--focused .asb-input {
  border-color: #409eff;
}

.asb-input::placeholder {
  color: #c0c4cc;
}

/* ===== Filter Icon ===== */
.asb-filter-icon {
  position: absolute;
  top: 12px;
  right: 10px;
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 2;
  height: 32px;
  width: 32px;
  border-radius: 8px;
  cursor: pointer;
  transition: background 0.2s ease;
}
.asb-filter-icon:hover {
  background: #f0f2f5;
}

/* ===== Search Icon ===== */
.asb-search-icon {
  position: absolute;
  left: 16px;
  top: 17px;
  pointer-events: none;
}
</style>

<template>
  <el-card class="search-panel" shadow="never">
    <el-form inline>
      <slot />
      <el-form-item>
        <el-button data-test="search" type="primary" @click="$emit('search')">查询</el-button>
        <el-button data-test="reset" @click="$emit('reset')">重置</el-button>
      </el-form-item>
    </el-form>
  </el-card>
</template>

<style scoped>
.search-panel {
  margin-bottom: 16px;
}
</style>

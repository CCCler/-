<template>
  <div>
    <div class="lab-page-header">
      <div>
        <h1>扩展模块</h1>
        <p>样品送检、电子记录本、科研活动、全景展示、数据对接与部署支撑。</p>
      </div>
    </div>

    <div class="lab-grid" style="grid-template-columns: repeat(3, minmax(0, 1fr))">
      <el-card
        v-for="item in ['样品送检', '电子记录本', '科研活动', '全景展示', '数据对接', '部署支撑']"
        :key="item"
        shadow="never"
      >
        <h3>{{ item }}</h3>
        <p>轻量入口与代表性列表，保留后续扩展边界。</p>
      </el-card>
    </div>
  </div>
</template>

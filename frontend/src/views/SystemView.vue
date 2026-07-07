<template>
  <div>
    <div class="lab-page-header">
      <div>
        <h1>系统管理</h1>
        <p>用户、角色、字典、接口日志和文件资源。</p>
      </div>
      <el-button type="primary">导入用户</el-button>
    </div>

    <el-tabs>
      <el-tab-pane label="用户管理">用户列表与角色分配</el-tab-pane>
      <el-tab-pane label="角色权限">RBAC 权限概览</el-tab-pane>
      <el-tab-pane label="接口日志">开放接口调用记录</el-tab-pane>
      <el-tab-pane label="系统健康">服务节点、日志和备份记录</el-tab-pane>
    </el-tabs>
  </div>
</template>

<template>
  <div>
    <div class="lab-page-header">
      <div>
        <h1>教学管理</h1>
        <p>课程、实验任务、学生提交和成绩评阅。</p>
      </div>
      <el-button type="primary">发布实验任务</el-button>
    </div>

    <el-card shadow="never">
      <el-table :data="[{ code: 'EXP-001', title: '物联网传感器采集实验', course: '软件工程实践', status: '进行中' }]">
        <el-table-column prop="code" label="任务编号" />
        <el-table-column prop="title" label="标题" />
        <el-table-column prop="course" label="课程" />
        <el-table-column prop="status" label="状态" />
      </el-table>
    </el-card>
  </div>
</template>

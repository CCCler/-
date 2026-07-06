<template>
  <div>
    <div class="lab-page-header">
      <div>
        <h1>鏁欏绠＄悊</h1>
        <p>璇剧▼銆佸疄楠屼换鍔°€佸鐢熸彁浜ゅ拰鎴愮哗璇勯槄銆?</p>
      </div>
      <el-button type="primary">鍙戝竷瀹為獙浠诲姟</el-button>
    </div>

    <el-card shadow="never">
      <el-table :data="[{ code: 'EXP-001', title: '鐗╄仈缃戜紶鎰熷櫒閲囬泦瀹為獙', course: '杞欢宸ョ▼瀹炶返', status: '杩涜涓?' }]">
        <el-table-column prop="code" label="浠诲姟缂栧彿" />
        <el-table-column prop="title" label="鏍囬" />
        <el-table-column prop="course" label="璇剧▼" />
        <el-table-column prop="status" label="鐘舵€?" />
      </el-table>
    </el-card>
  </div>
</template>

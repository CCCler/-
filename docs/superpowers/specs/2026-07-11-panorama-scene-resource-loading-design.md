# 全景场景资源动态加载设计

## 目标

让 3D 全景页面以 `panorama_scene.resource_url` 为场景模型的真实来源。当前 id 为 1 的场景应从 `/models/hemical_laboratory.glb` 加载，不再始终使用固定的 `/models/lab.glb`。

## 现状与根因

- 数据库中 `panorama_scene.id = 1` 的 `resource_url` 为 `/models/hemical_laboratory.glb`。
- 对应文件目前位于项目根目录 `models/hemical_laboratory.glb`，不属于 Vite 的静态资源目录，浏览器无法通过该 URL 获取。
- 后端已将 `resource_url` 以 `coverUrl` 返回，但 `PanoramaExplorer.vue` 重建场景时忽略该字段，固定加载 `/models/lab.glb`。

## 设计

1. 将 `models/hemical_laboratory.glb` 复制到 `frontend/public/models/hemical_laboratory.glb`，使 Vite 开发服务器和生产构建都能通过 `/models/hemical_laboratory.glb` 提供文件。
2. `PanoramaExplorer.vue` 在取得场景详情后，优先使用 `sceneDetail.coverUrl` 加载 GLB。
3. 当接口未返回可用资源地址时，回退到现有 `/models/lab.glb`，保持旧数据兼容性。
4. 保留现有模型缓存、场景克隆、热点聚焦和错误提示行为，不改变数据库内容或热点交互。

## 数据流

`panorama_scene.resource_url` → 后端场景详情的 `coverUrl` → `PanoramaExplorer.vue` → `GLTFLoader.loadAsync(url)` → Three.js 场景。

## 错误处理

资源不存在、格式错误或网络加载失败时，沿用现有 `modelError` 和 Element Plus 消息提示。回退仅用于接口没有资源地址的情况，不掩盖已配置但无法加载的错误 URL。

## 测试与验证

- 先修改组件测试，让场景详情返回 `/models/hemical_laboratory.glb`，断言 `GLTFLoader` 使用该地址；修改生产代码前确认测试因仍加载固定地址而失败。
- 增加或保留无资源地址时加载 `/models/lab.glb` 的回退断言。
- 运行 `PanoramaExplorer.test.ts` 和前端构建。
- 启动前端后请求 `/models/hemical_laboratory.glb`，确认返回成功且文件大小与源文件一致；再在页面确认 id=1 场景没有模型加载错误。

## 范围边界

本次只处理场景主 GLB 的静态发布和动态加载，不修改房间关联、数据库资源地址、热点映射或模型内容。

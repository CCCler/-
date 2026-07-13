-- 取消 AI 助手/会话模块，保留 AI 分析、预测、知识库和数字孪生。
DELETE rp FROM sys_role_permission rp
JOIN sys_permission p ON p.id = rp.permission_id
WHERE p.permission_code IN ('monitor:assistant:view', 'monitor:ai:chat');
DELETE FROM sys_permission WHERE permission_code IN ('monitor:assistant:view', 'monitor:ai:chat');
DROP TABLE IF EXISTS ai_chat_message;
DROP TABLE IF EXISTS ai_chat_session;
DROP TABLE IF EXISTS ai_prompt_template;

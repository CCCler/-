-- 无法从已过期票据解析用户时，仍需记录安全审计事件。
ALTER TABLE face_auth_log MODIFY user_id BIGINT NULL;

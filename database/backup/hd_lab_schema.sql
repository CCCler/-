-- MySQL dump 10.13  Distrib 8.0.17, for Win64 (x86_64)
--
-- Host: localhost    Database: lab_management
-- ------------------------------------------------------
-- Server version	8.0.17

/*!40101 SET @OLD_CHARACTER_SET_CLIENT=@@CHARACTER_SET_CLIENT */;
/*!40101 SET @OLD_CHARACTER_SET_RESULTS=@@CHARACTER_SET_RESULTS */;
/*!40101 SET @OLD_COLLATION_CONNECTION=@@COLLATION_CONNECTION */;
/*!50503 SET NAMES utf8mb4 */;
/*!40103 SET @OLD_TIME_ZONE=@@TIME_ZONE */;
/*!40103 SET TIME_ZONE='+00:00' */;
/*!40014 SET @OLD_UNIQUE_CHECKS=@@UNIQUE_CHECKS, UNIQUE_CHECKS=0 */;
/*!40014 SET @OLD_FOREIGN_KEY_CHECKS=@@FOREIGN_KEY_CHECKS, FOREIGN_KEY_CHECKS=0 */;
/*!40101 SET @OLD_SQL_MODE=@@SQL_MODE, SQL_MODE='NO_AUTO_VALUE_ON_ZERO' */;
/*!40111 SET @OLD_SQL_NOTES=@@SQL_NOTES, SQL_NOTES=0 */;

--
-- Table structure for table `access_record`
--

DROP TABLE IF EXISTS `access_record`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `access_record` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '进出记录ID',
  `user_id` bigint(20) NOT NULL COMMENT '用户ID',
  `room_id` bigint(20) DEFAULT NULL COMMENT '房间ID',
  `access_type` varchar(32) NOT NULL COMMENT '进入或离开',
  `access_time` datetime NOT NULL COMMENT '进出时间',
  `device_code` varchar(64) DEFAULT NULL COMMENT '门禁设备编码',
  `remark` varchar(255) DEFAULT NULL COMMENT '备注',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  KEY `idx_access_user_time` (`user_id`,`access_time`),
  KEY `idx_access_room_time` (`room_id`,`access_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='人员进出记录表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `activity_resource`
--

DROP TABLE IF EXISTS `activity_resource`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `activity_resource` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT 'activity resource ID',
  `activity_id` bigint(20) NOT NULL COMMENT 'research activity ID',
  `resource_name` varchar(128) NOT NULL COMMENT 'resource name',
  `resource_type` varchar(32) NOT NULL DEFAULT 'other' COMMENT 'resource type',
  `occupied_at` datetime DEFAULT NULL COMMENT 'occupied time',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT 'created time',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT 'updated time',
  `created_by` bigint(20) DEFAULT NULL COMMENT 'created by',
  `updated_by` bigint(20) DEFAULT NULL COMMENT 'updated by',
  `deleted` tinyint(4) NOT NULL DEFAULT '0' COMMENT 'deleted',
  PRIMARY KEY (`id`),
  KEY `idx_activity_resource_activity` (`activity_id`),
  KEY `idx_activity_resource_type` (`resource_type`)
) ENGINE=InnoDB AUTO_INCREMENT=11 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='activity resource table';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `admin_face_profile`
--

DROP TABLE IF EXISTS `admin_face_profile`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `admin_face_profile` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `user_id` bigint(20) NOT NULL,
  `face_embedding` mediumtext NOT NULL COMMENT '加密后的人脸特征向量',
  `model_name` varchar(128) NOT NULL,
  `model_version` varchar(64) NOT NULL,
  `enabled` tinyint(4) NOT NULL DEFAULT '1',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_admin_face_profile_user` (`user_id`),
  KEY `idx_admin_face_profile_user_enabled` (`user_id`,`enabled`)
) ENGINE=InnoDB AUTO_INCREMENT=2 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='管理员人脸特征档案';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `ai_action_audit`
--

DROP TABLE IF EXISTS `ai_action_audit`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `ai_action_audit` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `action_no` varchar(64) NOT NULL,
  `user_id` bigint(20) NOT NULL,
  `action_type` varchar(64) NOT NULL,
  `workflow_id` bigint(20) DEFAULT NULL,
  `workflow_step_id` bigint(20) DEFAULT NULL,
  `request_json` json NOT NULL,
  `summary` varchar(500) NOT NULL,
  `status` varchar(32) NOT NULL DEFAULT 'pending_confirmation',
  `expires_at` datetime NOT NULL,
  `confirmed_at` datetime DEFAULT NULL,
  `executed_at` datetime DEFAULT NULL,
  `result_json` json DEFAULT NULL,
  `failure_reason` varchar(500) DEFAULT NULL,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_ai_action_no` (`action_no`),
  KEY `idx_ai_action_user_status` (`user_id`,`status`,`created_at`),
  KEY `idx_ai_action_workflow` (`workflow_id`,`workflow_step_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='AI action audit';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `ai_analysis_explanation`
--

DROP TABLE IF EXISTS `ai_analysis_explanation`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `ai_analysis_explanation` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `analysis_type` varchar(64) NOT NULL,
  `target_id` bigint(20) NOT NULL,
  `content` varchar(2000) NOT NULL,
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_explanation_target` (`analysis_type`,`target_id`,`create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `ai_anomaly_result`
--

DROP TABLE IF EXISTS `ai_anomaly_result`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `ai_anomaly_result` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `target_type` varchar(20) NOT NULL,
  `target_id` bigint(20) NOT NULL,
  `model_name` varchar(64) NOT NULL,
  `anomaly_score` decimal(10,4) NOT NULL,
  `risk_level` varchar(20) NOT NULL,
  `reason` varchar(1000) NOT NULL,
  `analysis_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_anomaly_target_time` (`target_type`,`target_id`,`analysis_time`),
  KEY `idx_anomaly_level` (`risk_level`,`analysis_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `ai_workflow_instance`
--

DROP TABLE IF EXISTS `ai_workflow_instance`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `ai_workflow_instance` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `workflow_no` varchar(64) NOT NULL,
  `title` varchar(160) NOT NULL,
  `owner_id` bigint(20) NOT NULL,
  `status` varchar(32) NOT NULL DEFAULT 'in_progress',
  `current_step` varchar(64) NOT NULL DEFAULT 'room_reservation',
  `input_json` json DEFAULT NULL,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_ai_workflow_no` (`workflow_no`),
  KEY `idx_ai_workflow_owner_status` (`owner_id`,`status`,`updated_at`)
) ENGINE=InnoDB AUTO_INCREMENT=2 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='AI workflow instances';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `ai_workflow_step`
--

DROP TABLE IF EXISTS `ai_workflow_step`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `ai_workflow_step` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `workflow_id` bigint(20) NOT NULL,
  `step_key` varchar(64) NOT NULL,
  `step_order` int(11) NOT NULL,
  `status` varchar(32) NOT NULL DEFAULT 'locked',
  `draft_json` json DEFAULT NULL,
  `action_audit_id` bigint(20) DEFAULT NULL,
  `business_ref` varchar(128) DEFAULT NULL,
  `result_json` json DEFAULT NULL,
  `error_message` varchar(500) DEFAULT NULL,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_ai_workflow_step` (`workflow_id`,`step_key`),
  KEY `idx_ai_workflow_step_status` (`workflow_id`,`step_order`)
) ENGINE=InnoDB AUTO_INCREMENT=5 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='AI workflow steps';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `alarm_event`
--

DROP TABLE IF EXISTS `alarm_event`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `alarm_event` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `alarm_no` varchar(64) NOT NULL,
  `rule_id` bigint(20) NOT NULL,
  `alarm_type` varchar(32) NOT NULL,
  `alarm_level` tinyint(4) NOT NULL,
  `laboratory_id` bigint(20) DEFAULT NULL,
  `device_id` bigint(20) DEFAULT NULL,
  `point_id` bigint(20) DEFAULT NULL,
  `metric_code` varchar(64) DEFAULT NULL,
  `alarm_title` varchar(255) NOT NULL,
  `alarm_content` varchar(1000) DEFAULT NULL,
  `current_value` decimal(14,4) DEFAULT NULL,
  `threshold_value` decimal(14,4) DEFAULT NULL,
  `first_alarm_time` datetime NOT NULL,
  `last_alarm_time` datetime NOT NULL,
  `recover_time` datetime DEFAULT NULL,
  `close_time` datetime DEFAULT NULL,
  `status` varchar(20) NOT NULL DEFAULT 'PENDING',
  `handler_id` bigint(20) DEFAULT NULL,
  `handle_result` varchar(1000) DEFAULT NULL,
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `alarm_no` (`alarm_no`),
  KEY `idx_alarm_status_level` (`status`,`alarm_level`),
  KEY `idx_alarm_lab_time` (`laboratory_id`,`first_alarm_time`),
  KEY `idx_alarm_dedupe` (`rule_id`,`point_id`,`metric_code`,`status`)
) ENGINE=InnoDB AUTO_INCREMENT=4 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='告警事件';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `alarm_handle_record`
--

DROP TABLE IF EXISTS `alarm_handle_record`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `alarm_handle_record` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `alarm_id` bigint(20) NOT NULL,
  `operation_type` varchar(32) NOT NULL,
  `operation_content` varchar(1000) DEFAULT NULL,
  `operator_id` bigint(20) DEFAULT NULL,
  `operation_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_handle_alarm_time` (`alarm_id`,`operation_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='告警处理记录';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `alarm_rule`
--

DROP TABLE IF EXISTS `alarm_rule`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `alarm_rule` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `rule_name` varchar(128) NOT NULL,
  `alarm_type` varchar(32) NOT NULL DEFAULT 'ENVIRONMENT',
  `target_type` varchar(32) NOT NULL,
  `target_id` bigint(20) DEFAULT NULL,
  `metric_code` varchar(64) NOT NULL,
  `operator` varchar(4) NOT NULL,
  `threshold_value` decimal(14,4) NOT NULL,
  `duration_seconds` int(11) NOT NULL DEFAULT '0',
  `alarm_level` tinyint(4) NOT NULL,
  `enabled` tinyint(4) NOT NULL DEFAULT '1',
  `description` varchar(500) DEFAULT NULL,
  `create_user_id` bigint(20) DEFAULT NULL,
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_rule_match` (`metric_code`,`enabled`,`target_type`,`target_id`)
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='告警规则';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `api_client`
--

DROP TABLE IF EXISTS `api_client`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `api_client` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '客户端ID',
  `client_code` varchar(64) NOT NULL COMMENT '客户端编码',
  `client_name` varchar(128) NOT NULL COMMENT '客户端名称',
  `client_secret` varchar(128) NOT NULL COMMENT '客户端密钥',
  `status` varchar(32) NOT NULL DEFAULT 'enabled' COMMENT '状态',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `created_by` bigint(20) DEFAULT NULL COMMENT '创建人',
  `updated_by` bigint(20) DEFAULT NULL COMMENT '更新人',
  `deleted` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_api_client_code` (`client_code`)
) ENGINE=InnoDB AUTO_INCREMENT=2 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='开放接口客户端表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `api_log`
--

DROP TABLE IF EXISTS `api_log`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `api_log` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '接口日志ID',
  `client_id` bigint(20) DEFAULT NULL COMMENT '客户端ID',
  `path` varchar(255) NOT NULL COMMENT '接口路径',
  `method` varchar(16) NOT NULL COMMENT '请求方法',
  `status_code` int(11) NOT NULL COMMENT '状态码',
  `cost_ms` int(11) NOT NULL COMMENT '耗时毫秒',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  KEY `idx_api_log_client_time` (`client_id`,`created_at`),
  KEY `idx_api_log_path_time` (`path`,`created_at`)
) ENGINE=InnoDB AUTO_INCREMENT=4 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='接口日志表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `api_token`
--

DROP TABLE IF EXISTS `api_token`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `api_token` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '开放接口Token ID',
  `client_id` bigint(20) NOT NULL COMMENT '客户端ID',
  `access_token` varchar(255) NOT NULL COMMENT '访问Token',
  `token_type` varchar(32) NOT NULL DEFAULT 'Bearer' COMMENT 'Token类型',
  `scope` varchar(255) NOT NULL DEFAULT '' COMMENT '授权范围',
  `expires_at` datetime NOT NULL COMMENT '过期时间',
  `revoked` tinyint(4) NOT NULL DEFAULT '0' COMMENT '是否吊销',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_api_token` (`access_token`),
  KEY `idx_api_token_client_time` (`client_id`,`expires_at`)
) ENGINE=InnoDB AUTO_INCREMENT=2 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='开放接口Token表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `backup_record`
--

DROP TABLE IF EXISTS `backup_record`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `backup_record` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '备份记录ID',
  `backup_type` varchar(64) NOT NULL COMMENT '备份类型',
  `file_path` varchar(500) NOT NULL COMMENT '文件路径',
  `status` varchar(32) NOT NULL DEFAULT 'recorded' COMMENT '状态',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `created_by` bigint(20) DEFAULT NULL COMMENT '创建人',
  PRIMARY KEY (`id`),
  KEY `idx_backup_record_type_time` (`backup_type`,`created_at`)
) ENGINE=InnoDB AUTO_INCREMENT=3 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='备份记录表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `course`
--

DROP TABLE IF EXISTS `course`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `course` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '课程ID',
  `course_code` varchar(64) NOT NULL COMMENT '课程编号',
  `name` varchar(128) NOT NULL COMMENT '课程名称',
  `teacher_id` bigint(20) NOT NULL COMMENT '任课教师',
  `semester` varchar(64) NOT NULL COMMENT '学期',
  `status` varchar(32) NOT NULL DEFAULT 'draft' COMMENT '状态',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `created_by` bigint(20) DEFAULT NULL COMMENT '创建人',
  `updated_by` bigint(20) DEFAULT NULL COMMENT '更新人',
  `deleted` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_course_code` (`course_code`),
  KEY `idx_course_teacher` (`teacher_id`,`status`)
) ENGINE=InnoDB AUTO_INCREMENT=2962 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='课程表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `course_class`
--

DROP TABLE IF EXISTS `course_class`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `course_class` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '课程班级关系ID',
  `course_id` bigint(20) NOT NULL COMMENT '课程ID',
  `class_id` bigint(20) NOT NULL COMMENT '教学班级ID',
  `status` varchar(32) NOT NULL DEFAULT 'active' COMMENT '关系状态',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `created_by` bigint(20) DEFAULT NULL COMMENT '创建人',
  `updated_by` bigint(20) DEFAULT NULL COMMENT '更新人',
  `deleted` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_course_class` (`course_id`,`class_id`),
  KEY `idx_course_class_class` (`class_id`,`status`,`deleted`),
  KEY `idx_course_class_course` (`course_id`,`status`,`deleted`)
) ENGINE=InnoDB AUTO_INCREMENT=2807 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='课程班级关系表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `data_dictionary`
--

DROP TABLE IF EXISTS `data_dictionary`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `data_dictionary` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '字典ID',
  `dict_type` varchar(64) NOT NULL COMMENT '字典类型',
  `dict_code` varchar(64) NOT NULL COMMENT '字典编码',
  `dict_label` varchar(128) NOT NULL COMMENT '字典标签',
  `sort_order` int(11) NOT NULL DEFAULT '0' COMMENT '排序',
  `enabled` tinyint(4) NOT NULL DEFAULT '1' COMMENT '是否启用',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_data_dictionary` (`dict_type`,`dict_code`),
  KEY `idx_data_dictionary_type` (`dict_type`,`enabled`)
) ENGINE=InnoDB AUTO_INCREMENT=11 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='数据字典表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `deploy_config`
--

DROP TABLE IF EXISTS `deploy_config`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `deploy_config` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `config_key` varchar(128) NOT NULL,
  `config_value` varchar(500) NOT NULL,
  `environment` varchar(64) NOT NULL DEFAULT 'local',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_deploy_config_key_env` (`config_key`,`environment`)
) ENGINE=InnoDB AUTO_INCREMENT=3 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='部署配置记录';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `device_failure_prediction`
--

DROP TABLE IF EXISTS `device_failure_prediction`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `device_failure_prediction` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `device_id` bigint(20) NOT NULL,
  `predict_days` int(11) NOT NULL,
  `failure_probability` decimal(8,4) NOT NULL,
  `risk_level` varchar(20) NOT NULL,
  `reason` varchar(1000) NOT NULL,
  `predict_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_failure_device_time` (`device_id`,`predict_time`),
  KEY `idx_failure_level` (`risk_level`,`predict_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `device_health_record`
--

DROP TABLE IF EXISTS `device_health_record`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `device_health_record` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `device_id` bigint(20) NOT NULL,
  `health_score` int(11) NOT NULL,
  `health_level` varchar(20) NOT NULL,
  `reason` varchar(1000) NOT NULL,
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_health_device_time` (`device_id`,`create_time`),
  KEY `idx_health_level_time` (`health_level`,`create_time`)
) ENGINE=InnoDB AUTO_INCREMENT=25 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='设备健康评分趋势';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `device_health_snapshot`
--

DROP TABLE IF EXISTS `device_health_snapshot`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `device_health_snapshot` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `device_id` bigint(20) NOT NULL,
  `health_score` int(11) NOT NULL,
  `record_date` date NOT NULL,
  `reason` varchar(1000) NOT NULL,
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_health_snapshot` (`device_id`,`record_date`),
  KEY `idx_health_snapshot_date` (`record_date`,`health_score`)
) ENGINE=InnoDB AUTO_INCREMENT=25 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='设备每日健康快照';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `device_risk_analysis`
--

DROP TABLE IF EXISTS `device_risk_analysis`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `device_risk_analysis` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `device_id` bigint(20) NOT NULL,
  `risk_score` int(11) NOT NULL,
  `risk_level` varchar(20) NOT NULL,
  `risk_reason` varchar(1000) NOT NULL,
  `analysis_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_risk_device_time` (`device_id`,`analysis_time`),
  KEY `idx_risk_level_score` (`risk_level`,`risk_score`)
) ENGINE=InnoDB AUTO_INCREMENT=649 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='设备风险分析结果';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `device_runtime_record`
--

DROP TABLE IF EXISTS `device_runtime_record`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `device_runtime_record` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `device_id` bigint(20) NOT NULL,
  `laboratory_id` bigint(20) NOT NULL,
  `runtime_status` varchar(20) NOT NULL,
  `start_time` datetime NOT NULL,
  `end_time` datetime DEFAULT NULL,
  `duration_seconds` bigint(20) DEFAULT NULL,
  `operator_id` bigint(20) DEFAULT NULL,
  `source` varchar(32) NOT NULL DEFAULT 'MANUAL',
  `remark` varchar(500) DEFAULT NULL,
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_runtime_device_time` (`device_id`,`start_time`),
  KEY `idx_runtime_lab_time` (`laboratory_id`,`start_time`)
) ENGINE=InnoDB AUTO_INCREMENT=5 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='设备运行记录';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `duty_area`
--

DROP TABLE IF EXISTS `duty_area`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `duty_area` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `name` varchar(128) NOT NULL,
  `location` varchar(255) DEFAULT NULL,
  `status` varchar(32) NOT NULL DEFAULT 'enabled',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `deleted` tinyint(4) NOT NULL DEFAULT '0',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_duty_area_name` (`name`)
) ENGINE=InnoDB AUTO_INCREMENT=5 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='卫生值日区域';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `duty_checkin`
--

DROP TABLE IF EXISTS `duty_checkin`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `duty_checkin` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `schedule_id` bigint(20) NOT NULL,
  `photo_url` varchar(500) NOT NULL,
  `remark` varchar(500) DEFAULT NULL,
  `checked_in_at` datetime NOT NULL,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `created_by` bigint(20) DEFAULT NULL,
  `deleted` tinyint(4) NOT NULL DEFAULT '0',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_duty_checkin_schedule` (`schedule_id`)
) ENGINE=InnoDB AUTO_INCREMENT=4 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='卫生值日打卡';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `duty_schedule`
--

DROP TABLE IF EXISTS `duty_schedule`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `duty_schedule` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `schedule_no` varchar(64) NOT NULL,
  `area_id` bigint(20) NOT NULL,
  `user_id` bigint(20) NOT NULL,
  `duty_date` date NOT NULL,
  `status` varchar(32) NOT NULL DEFAULT 'scheduled',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `created_by` bigint(20) DEFAULT NULL,
  `updated_by` bigint(20) DEFAULT NULL,
  `deleted` tinyint(4) NOT NULL DEFAULT '0',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_duty_schedule_no` (`schedule_no`),
  UNIQUE KEY `uk_duty_area_user_date` (`area_id`,`user_id`,`duty_date`),
  KEY `idx_duty_schedule_date_status` (`duty_date`,`status`)
) ENGINE=InnoDB AUTO_INCREMENT=5 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='卫生值日排班';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `efficiency_metric`
--

DROP TABLE IF EXISTS `efficiency_metric`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `efficiency_metric` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '指标ID',
  `metric_code` varchar(64) NOT NULL COMMENT '指标编码',
  `name` varchar(128) NOT NULL COMMENT '指标名称',
  `formula` varchar(500) DEFAULT NULL COMMENT '计算口径',
  `period` varchar(32) NOT NULL COMMENT '周期',
  `enabled` tinyint(4) NOT NULL DEFAULT '1' COMMENT '是否启用',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `created_by` bigint(20) DEFAULT NULL COMMENT '创建人',
  `updated_by` bigint(20) DEFAULT NULL COMMENT '更新人',
  `deleted` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_efficiency_metric_code` (`metric_code`)
) ENGINE=InnoDB AUTO_INCREMENT=5 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='效能指标表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `eln_attachment`
--

DROP TABLE IF EXISTS `eln_attachment`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `eln_attachment` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '附件ID',
  `entry_id` bigint(20) NOT NULL COMMENT '记录条目ID',
  `file_name` varchar(255) NOT NULL COMMENT '文件名',
  `file_type` varchar(64) NOT NULL COMMENT '文件类型',
  `file_size` bigint(20) NOT NULL DEFAULT '0' COMMENT '文件大小',
  `file_path` varchar(500) NOT NULL COMMENT '文件路径',
  `uploader_id` bigint(20) DEFAULT NULL COMMENT '上传人',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  KEY `idx_eln_attachment_entry` (`entry_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='电子实验记录附件表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `eln_entry`
--

DROP TABLE IF EXISTS `eln_entry`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `eln_entry` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '记录条目ID',
  `entry_no` varchar(64) DEFAULT NULL COMMENT '记录编号',
  `notebook_id` bigint(20) NOT NULL COMMENT '记录本ID',
  `author_id` bigint(20) NOT NULL COMMENT '作者',
  `title` varchar(128) NOT NULL COMMENT '标题',
  `content` text COMMENT '内容',
  `version` int(11) NOT NULL DEFAULT '1' COMMENT '版本',
  `status` varchar(32) NOT NULL DEFAULT 'draft' COMMENT '状态',
  `submitted_at` datetime DEFAULT NULL COMMENT '提交时间',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `created_by` bigint(20) DEFAULT NULL COMMENT '创建人',
  `updated_by` bigint(20) DEFAULT NULL COMMENT '更新人',
  `deleted` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除',
  PRIMARY KEY (`id`),
  KEY `idx_eln_entry_notebook` (`notebook_id`,`version`),
  KEY `idx_eln_entry_author` (`author_id`,`status`)
) ENGINE=InnoDB AUTO_INCREMENT=3 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='电子实验记录条目表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `eln_entry_version`
--

DROP TABLE IF EXISTS `eln_entry_version`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `eln_entry_version` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '版本记录ID',
  `entry_id` bigint(20) NOT NULL COMMENT '记录条目ID',
  `entry_no` varchar(64) NOT NULL COMMENT '记录编号',
  `version` int(11) NOT NULL COMMENT '版本号',
  `title` varchar(128) NOT NULL COMMENT '该版本标题',
  `content` text COMMENT '该版本正文',
  `attachments` text COMMENT '该版本附件JSON',
  `editor_id` bigint(20) NOT NULL COMMENT '编辑人ID',
  `change_summary` varchar(500) DEFAULT NULL COMMENT '变更说明',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  KEY `idx_entry_version_entry` (`entry_id`,`version`)
) ENGINE=InnoDB AUTO_INCREMENT=2 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='实验记录版本历史表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `eln_notebook`
--

DROP TABLE IF EXISTS `eln_notebook`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `eln_notebook` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '记录本ID',
  `notebook_no` varchar(64) DEFAULT NULL COMMENT '记录本编号',
  `owner_id` bigint(20) NOT NULL COMMENT '拥有者',
  `title` varchar(128) NOT NULL COMMENT '标题',
  `experiment` varchar(255) DEFAULT NULL COMMENT '所属实验',
  `template_id` bigint(20) DEFAULT NULL COMMENT '模板ID',
  `status` varchar(32) NOT NULL DEFAULT 'active' COMMENT '状态',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `created_by` bigint(20) DEFAULT NULL COMMENT '创建人',
  `updated_by` bigint(20) DEFAULT NULL COMMENT '更新人',
  `deleted` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除',
  PRIMARY KEY (`id`),
  KEY `idx_eln_notebook_owner` (`owner_id`,`status`)
) ENGINE=InnoDB AUTO_INCREMENT=3 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='电子实验记录本表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `eln_review`
--

DROP TABLE IF EXISTS `eln_review`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `eln_review` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '批注ID',
  `entry_id` bigint(20) NOT NULL COMMENT '记录条目ID',
  `entry_version` int(11) DEFAULT NULL COMMENT '批注时的版本号',
  `reviewer_id` bigint(20) NOT NULL COMMENT '批注人ID',
  `comment` text NOT NULL COMMENT '批注意见',
  `conclusion` varchar(32) DEFAULT NULL COMMENT '结论',
  `status` varchar(32) NOT NULL DEFAULT 'reviewed' COMMENT '状态',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `created_by` bigint(20) DEFAULT NULL,
  `updated_by` bigint(20) DEFAULT NULL,
  `deleted` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除',
  PRIMARY KEY (`id`),
  KEY `idx_eln_review_entry` (`entry_id`,`created_at`),
  KEY `idx_eln_review_reviewer` (`reviewer_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='电子实验记录批注表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `eln_template`
--

DROP TABLE IF EXISTS `eln_template`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `eln_template` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '模板ID',
  `template_name` varchar(128) NOT NULL COMMENT '模板名称',
  `description` varchar(500) DEFAULT NULL COMMENT '模板说明',
  `sections` text COMMENT '模板节定义 JSON',
  `status` varchar(32) NOT NULL DEFAULT 'enabled' COMMENT '状态',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `created_by` bigint(20) DEFAULT NULL,
  `updated_by` bigint(20) DEFAULT NULL,
  `deleted` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_eln_template_name` (`template_name`)
) ENGINE=InnoDB AUTO_INCREMENT=3 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='实验记录模板表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `energy_prediction_record`
--

DROP TABLE IF EXISTS `energy_prediction_record`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `energy_prediction_record` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `target_type` varchar(20) NOT NULL,
  `target_id` bigint(20) NOT NULL,
  `predict_date` date NOT NULL,
  `predict_value` decimal(18,4) NOT NULL,
  `confidence` decimal(5,2) NOT NULL,
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_energy_prediction` (`target_type`,`target_id`,`predict_date`),
  KEY `idx_energy_prediction_date` (`predict_date`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `energy_record`
--

DROP TABLE IF EXISTS `energy_record`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `energy_record` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `laboratory_id` bigint(20) NOT NULL,
  `device_id` bigint(20) DEFAULT NULL,
  `energy_type` varchar(20) NOT NULL,
  `current_value` decimal(16,4) DEFAULT NULL,
  `consume_value` decimal(16,4) NOT NULL,
  `unit` varchar(20) NOT NULL,
  `collect_time` datetime NOT NULL,
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_energy_lab_type_time` (`laboratory_id`,`energy_type`,`collect_time`),
  KEY `idx_energy_device_type_time` (`device_id`,`energy_type`,`collect_time`)
) ENGINE=InnoDB AUTO_INCREMENT=169 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='真实能耗采集记录';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `energy_statistics`
--

DROP TABLE IF EXISTS `energy_statistics`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `energy_statistics` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `target_type` varchar(20) NOT NULL,
  `target_id` bigint(20) NOT NULL,
  `energy_type` varchar(20) NOT NULL,
  `statistics_date` date NOT NULL,
  `total_consume` decimal(18,4) NOT NULL,
  `average_consume` decimal(18,4) NOT NULL,
  `peak_consume` decimal(18,4) NOT NULL,
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_energy_statistics` (`target_type`,`target_id`,`energy_type`,`statistics_date`),
  KEY `idx_energy_statistics_date` (`statistics_date`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='能耗日统计缓存';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `equipment_borrow`
--

DROP TABLE IF EXISTS `equipment_borrow`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `equipment_borrow` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '借用ID',
  `borrow_no` varchar(64) NOT NULL COMMENT '借用单号',
  `equipment_id` bigint(20) NOT NULL COMMENT '设备ID',
  `applicant_id` bigint(20) NOT NULL COMMENT '申请人',
  `start_time` datetime NOT NULL COMMENT '借用开始时间',
  `end_time` datetime NOT NULL COMMENT '借用结束时间',
  `purpose` varchar(500) NOT NULL COMMENT '用途',
  `status` varchar(32) NOT NULL DEFAULT 'pending' COMMENT '状态',
  `approve_user_id` bigint(20) DEFAULT NULL COMMENT '审批人',
  `approve_time` datetime DEFAULT NULL COMMENT '审批时间',
  `approve_comment` varchar(500) DEFAULT NULL COMMENT '审批意见',
  `return_time` datetime DEFAULT NULL COMMENT '实际归还时间',
  `return_check` varchar(500) DEFAULT NULL COMMENT '归还验收说明',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `created_by` bigint(20) DEFAULT NULL COMMENT '创建人',
  `updated_by` bigint(20) DEFAULT NULL COMMENT '更新人',
  `deleted` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_equipment_borrow_no` (`borrow_no`),
  KEY `idx_borrow_equipment_time` (`equipment_id`,`start_time`,`end_time`,`status`),
  KEY `idx_borrow_applicant` (`applicant_id`,`status`)
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='设备借用表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `experiment_attendance`
--

DROP TABLE IF EXISTS `experiment_attendance`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `experiment_attendance` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '实验签到ID',
  `process_id` bigint(20) NOT NULL COMMENT '实验过程ID',
  `student_id` bigint(20) NOT NULL COMMENT '学生用户ID',
  `check_in_at` datetime DEFAULT NULL COMMENT '签到时间',
  `check_out_at` datetime DEFAULT NULL COMMENT '签退时间',
  `status` varchar(32) NOT NULL DEFAULT 'pending' COMMENT '签到状态',
  `source` varchar(32) DEFAULT NULL COMMENT '签到来源',
  `managed_reason` varchar(500) DEFAULT NULL COMMENT '教师补录或更正原因',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `created_by` bigint(20) DEFAULT NULL COMMENT '创建人',
  `updated_by` bigint(20) DEFAULT NULL COMMENT '更新人',
  `deleted` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_attendance_process_student` (`process_id`,`student_id`),
  KEY `idx_attendance_student` (`student_id`,`status`),
  KEY `idx_attendance_process_status` (`process_id`,`status`,`deleted`)
) ENGINE=InnoDB AUTO_INCREMENT=56 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='实验签到表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `experiment_process`
--

DROP TABLE IF EXISTS `experiment_process`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `experiment_process` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '实验过程ID',
  `process_no` varchar(64) NOT NULL COMMENT '实验过程编号',
  `task_id` bigint(20) NOT NULL COMMENT '实验任务ID',
  `class_id` bigint(20) NOT NULL COMMENT '教学班级ID',
  `student_id` bigint(20) DEFAULT NULL COMMENT '当前实验学生ID',
  `room_id` bigint(20) DEFAULT NULL COMMENT '实际实验室ID',
  `reservation_id` bigint(20) DEFAULT NULL COMMENT '场地预约ID',
  `start_time` datetime NOT NULL COMMENT '计划开始时间',
  `end_time` datetime NOT NULL COMMENT '计划结束时间',
  `actual_start_time` datetime DEFAULT NULL COMMENT '实际开始时间',
  `actual_end_time` datetime DEFAULT NULL COMMENT '实际结束时间',
  `status` varchar(32) NOT NULL DEFAULT 'planned' COMMENT '过程状态',
  `remark` varchar(1000) DEFAULT NULL COMMENT '过程说明',
  `version` int(11) NOT NULL DEFAULT '0' COMMENT '乐观锁版本',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `created_by` bigint(20) DEFAULT NULL COMMENT '创建人',
  `updated_by` bigint(20) DEFAULT NULL COMMENT '更新人',
  `deleted` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_experiment_process_no` (`process_no`),
  KEY `idx_process_task_status` (`task_id`,`status`,`deleted`),
  KEY `idx_process_class_time` (`class_id`,`start_time`,`end_time`),
  KEY `idx_process_room_time` (`room_id`,`start_time`,`end_time`,`status`),
  KEY `idx_process_reservation` (`reservation_id`),
  KEY `idx_process_student_task_status` (`student_id`,`task_id`,`status`,`deleted`)
) ENGINE=InnoDB AUTO_INCREMENT=1247 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='实验过程表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `experiment_process_equipment`
--

DROP TABLE IF EXISTS `experiment_process_equipment`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `experiment_process_equipment` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '实验过程设备记录ID',
  `process_id` bigint(20) NOT NULL COMMENT '实验过程ID',
  `equipment_id` bigint(20) NOT NULL COMMENT '设备ID',
  `user_id` bigint(20) DEFAULT NULL COMMENT '设备使用人ID',
  `borrow_id` bigint(20) DEFAULT NULL COMMENT '设备借用记录ID',
  `quantity` int(11) NOT NULL DEFAULT '1' COMMENT '使用数量',
  `status` varchar(32) NOT NULL DEFAULT 'allocated' COMMENT '使用状态',
  `usage_source` varchar(32) DEFAULT NULL COMMENT '使用登记来源：manual/qr',
  `allocated_at` datetime DEFAULT NULL COMMENT '分配时间',
  `actual_return_at` datetime DEFAULT NULL COMMENT '实际归还时间',
  `remark` varchar(500) DEFAULT NULL COMMENT '使用说明',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `created_by` bigint(20) DEFAULT NULL COMMENT '创建人',
  `updated_by` bigint(20) DEFAULT NULL COMMENT '更新人',
  `deleted` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_process_equipment` (`process_id`,`equipment_id`),
  KEY `idx_process_equipment_equipment` (`equipment_id`,`status`,`deleted`),
  KEY `idx_process_equipment_borrow` (`borrow_id`),
  KEY `idx_process_equipment_idempotent` (`process_id`,`user_id`,`equipment_id`,`status`,`deleted`)
) ENGINE=InnoDB AUTO_INCREMENT=260 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='实验过程设备使用记录表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `experiment_process_log`
--

DROP TABLE IF EXISTS `experiment_process_log`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `experiment_process_log` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '实验过程日志ID',
  `process_id` bigint(20) NOT NULL COMMENT '实验过程ID',
  `operator_id` bigint(20) NOT NULL COMMENT '操作人ID',
  `action_type` varchar(64) NOT NULL COMMENT '动作类型',
  `content` varchar(1000) DEFAULT NULL COMMENT '日志内容',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `created_by` bigint(20) DEFAULT NULL COMMENT '创建人',
  `updated_by` bigint(20) DEFAULT NULL COMMENT '更新人',
  `deleted` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除',
  PRIMARY KEY (`id`),
  KEY `idx_process_log_process` (`process_id`,`created_at`,`deleted`),
  KEY `idx_process_log_operator` (`operator_id`,`created_at`)
) ENGINE=InnoDB AUTO_INCREMENT=1186 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='实验过程动作日志表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `experiment_reservation`
--

DROP TABLE IF EXISTS `experiment_reservation`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `experiment_reservation` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '教学实验预约ID',
  `reservation_no` varchar(64) NOT NULL COMMENT '教学预约编号',
  `task_id` bigint(20) NOT NULL COMMENT '实验任务ID',
  `teacher_id` bigint(20) NOT NULL COMMENT '申请教师ID',
  `class_id` bigint(20) DEFAULT NULL COMMENT '教学班级ID；历史空值按任务课程全部有效班级兼容',
  `room_id` bigint(20) NOT NULL COMMENT '实验室ID',
  `room_reservation_id` bigint(20) DEFAULT NULL COMMENT '权威场地预约ID；历史记录允许为空',
  `start_time` datetime NOT NULL COMMENT '预约开始时间',
  `end_time` datetime NOT NULL COMMENT '预约结束时间',
  `student_count` int(11) NOT NULL COMMENT '学生人数',
  `status` varchar(32) NOT NULL DEFAULT 'pending' COMMENT '预约状态',
  `apply_reason` varchar(500) NOT NULL COMMENT '申请原因',
  `approve_user_id` bigint(20) DEFAULT NULL COMMENT '审批人ID',
  `approve_time` datetime DEFAULT NULL COMMENT '审批时间',
  `approve_comment` varchar(500) DEFAULT NULL COMMENT '审批、驳回或取消说明',
  `version` int(11) NOT NULL DEFAULT '0' COMMENT '并发版本',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `created_by` bigint(20) DEFAULT NULL COMMENT '创建人',
  `updated_by` bigint(20) DEFAULT NULL COMMENT '更新人',
  `deleted` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_experiment_reservation_no` (`reservation_no`),
  KEY `idx_experiment_reservation_room_time` (`room_id`,`start_time`,`end_time`,`status`,`deleted`),
  KEY `idx_experiment_reservation_teacher_time` (`teacher_id`,`start_time`,`end_time`,`status`,`deleted`),
  KEY `idx_experiment_reservation_task` (`task_id`,`status`,`deleted`),
  KEY `idx_experiment_reservation_class_time` (`class_id`,`start_time`,`end_time`,`status`,`deleted`),
  KEY `idx_experiment_reservation_room_link` (`room_reservation_id`,`deleted`)
) ENGINE=InnoDB AUTO_INCREMENT=1038 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='教学实验预约表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `experiment_submission`
--

DROP TABLE IF EXISTS `experiment_submission`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `experiment_submission` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '实验提交ID',
  `task_id` bigint(20) NOT NULL COMMENT '实验任务ID',
  `student_id` bigint(20) NOT NULL COMMENT '学生ID',
  `content` text COMMENT '提交内容',
  `file_id` bigint(20) DEFAULT NULL COMMENT '附件文件ID',
  `score` decimal(5,2) DEFAULT NULL COMMENT '分数',
  `status` varchar(32) NOT NULL DEFAULT 'submitted' COMMENT '状态',
  `submitted_at` datetime NOT NULL COMMENT '提交时间',
  `current_version` int(11) DEFAULT '1' COMMENT '当前提交版本',
  `is_late` tinyint(4) DEFAULT '0' COMMENT '是否迟交',
  `returned_at` datetime DEFAULT NULL COMMENT '退回时间',
  `returned_by` bigint(20) DEFAULT NULL COMMENT '退回人',
  `return_comment` varchar(1000) DEFAULT NULL COMMENT '退回意见',
  `review_comment` varchar(1000) DEFAULT NULL COMMENT '评语',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `created_by` bigint(20) DEFAULT NULL COMMENT '创建人',
  `updated_by` bigint(20) DEFAULT NULL COMMENT '更新人',
  `deleted` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_submission_task_student` (`task_id`,`student_id`),
  KEY `idx_submission_student` (`student_id`,`status`)
) ENGINE=InnoDB AUTO_INCREMENT=637 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='实验提交表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `experiment_submission_file`
--

DROP TABLE IF EXISTS `experiment_submission_file`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `experiment_submission_file` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '提交文件关联ID',
  `submission_id` bigint(20) NOT NULL COMMENT '实验提交ID',
  `version_no` int(11) NOT NULL COMMENT '提交版本号',
  `file_id` bigint(20) NOT NULL COMMENT '通用文件资源ID',
  `sort_order` int(11) NOT NULL DEFAULT '0' COMMENT '显示顺序',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `created_by` bigint(20) DEFAULT NULL COMMENT '创建人',
  `updated_by` bigint(20) DEFAULT NULL COMMENT '更新人',
  `deleted` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_submission_version_file` (`submission_id`,`version_no`,`file_id`),
  KEY `idx_submission_file_current` (`submission_id`,`version_no`,`sort_order`,`deleted`),
  KEY `idx_submission_file_resource` (`file_id`,`deleted`)
) ENGINE=InnoDB AUTO_INCREMENT=24 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='实验提交版本文件关联表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `experiment_submission_review`
--

DROP TABLE IF EXISTS `experiment_submission_review`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `experiment_submission_review` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '批阅记录ID',
  `submission_id` bigint(20) NOT NULL COMMENT '实验提交ID',
  `submission_version` int(11) NOT NULL COMMENT '被批阅的提交版本',
  `reviewer_id` bigint(20) NOT NULL COMMENT '批阅教师ID',
  `total_score` decimal(5,2) NOT NULL COMMENT '任务满分快照',
  `score` decimal(5,2) DEFAULT NULL COMMENT '本次得分',
  `comment` varchar(1000) DEFAULT NULL COMMENT '批阅评价',
  `review_status` varchar(32) NOT NULL DEFAULT 'reviewing' COMMENT '批阅状态',
  `review_time` datetime DEFAULT NULL COMMENT '完成批阅时间',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `created_by` bigint(20) DEFAULT NULL COMMENT '创建人',
  `updated_by` bigint(20) DEFAULT NULL COMMENT '更新人',
  `deleted` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除',
  PRIMARY KEY (`id`),
  KEY `idx_submission_review_submission` (`submission_id`,`created_at`,`deleted`),
  KEY `idx_submission_review_reviewer` (`reviewer_id`,`review_status`,`deleted`),
  KEY `idx_submission_review_version` (`submission_id`,`submission_version`,`review_status`)
) ENGINE=InnoDB AUTO_INCREMENT=184 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='实验提交批阅记录表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `experiment_task`
--

DROP TABLE IF EXISTS `experiment_task`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `experiment_task` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '实验任务ID',
  `task_no` varchar(64) NOT NULL COMMENT '任务编号',
  `course_id` bigint(20) NOT NULL COMMENT '课程ID',
  `title` varchar(128) NOT NULL COMMENT '任务标题',
  `room_id` bigint(20) DEFAULT NULL COMMENT '推荐实验室',
  `content` text COMMENT '任务说明',
  `deadline` datetime NOT NULL COMMENT '截止时间',
  `total_score` decimal(5,2) DEFAULT '100.00' COMMENT '任务满分',
  `status` varchar(32) NOT NULL DEFAULT 'draft' COMMENT '状态',
  `published_at` datetime DEFAULT NULL COMMENT '发布时间',
  `closed_at` datetime DEFAULT NULL COMMENT '关闭时间',
  `archived_at` datetime DEFAULT NULL COMMENT '归档时间',
  `version` int(11) DEFAULT '0' COMMENT '乐观锁版本',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `created_by` bigint(20) DEFAULT NULL COMMENT '创建人',
  `updated_by` bigint(20) DEFAULT NULL COMMENT '更新人',
  `deleted` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_experiment_task_no` (`task_no`),
  KEY `idx_experiment_task_course` (`course_id`,`status`),
  KEY `idx_experiment_task_deadline` (`deadline`)
) ENGINE=InnoDB AUTO_INCREMENT=2785 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='实验任务表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `experiment_task_attachment`
--

DROP TABLE IF EXISTS `experiment_task_attachment`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `experiment_task_attachment` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '任务附件关联ID',
  `task_id` bigint(20) NOT NULL COMMENT '实验任务ID',
  `file_id` bigint(20) NOT NULL COMMENT '通用文件资源ID',
  `sort_order` int(11) NOT NULL DEFAULT '0' COMMENT '显示顺序',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `created_by` bigint(20) DEFAULT NULL COMMENT '创建人',
  `updated_by` bigint(20) DEFAULT NULL COMMENT '更新人',
  `deleted` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_task_attachment` (`task_id`,`file_id`),
  KEY `idx_task_attachment_file` (`file_id`,`deleted`),
  KEY `idx_task_attachment_task` (`task_id`,`sort_order`,`deleted`)
) ENGINE=InnoDB AUTO_INCREMENT=26 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='实验任务附件关联表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `experiment_task_equipment`
--

DROP TABLE IF EXISTS `experiment_task_equipment`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `experiment_task_equipment` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '任务设备需求ID',
  `task_id` bigint(20) NOT NULL COMMENT '实验任务ID',
  `equipment_id` bigint(20) DEFAULT NULL COMMENT '指定设备ID',
  `equipment_type` varchar(64) DEFAULT NULL COMMENT '设备类型需求',
  `required_quantity` int(11) NOT NULL DEFAULT '1' COMMENT '需求数量',
  `remark` varchar(500) DEFAULT NULL COMMENT '需求说明',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `created_by` bigint(20) DEFAULT NULL COMMENT '创建人',
  `updated_by` bigint(20) DEFAULT NULL COMMENT '更新人',
  `deleted` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除',
  PRIMARY KEY (`id`),
  KEY `idx_task_equipment_task` (`task_id`,`deleted`),
  KEY `idx_task_equipment_equipment` (`equipment_id`,`deleted`),
  KEY `idx_task_equipment_type` (`equipment_type`,`deleted`)
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='实验任务设备需求表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `extension_module`
--

DROP TABLE IF EXISTS `extension_module`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `extension_module` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `module_key` varchar(32) NOT NULL,
  `module_name` varchar(128) NOT NULL,
  `subsystem` varchar(128) NOT NULL,
  `description` varchar(500) NOT NULL,
  `roles_json` json NOT NULL,
  `statuses_json` json NOT NULL,
  `features_json` json NOT NULL,
  `flow_json` json NOT NULL,
  `tables_json` json NOT NULL,
  `sort_order` int(11) NOT NULL DEFAULT '0',
  `enabled` tinyint(4) NOT NULL DEFAULT '1',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_extension_module_key` (`module_key`)
) ENGINE=InnoDB AUTO_INCREMENT=8 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='扩展模块目录';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `extension_module_endpoint`
--

DROP TABLE IF EXISTS `extension_module_endpoint`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `extension_module_endpoint` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `module_key` varchar(32) NOT NULL,
  `feature` varchar(128) NOT NULL,
  `method` varchar(16) NOT NULL,
  `path` varchar(255) NOT NULL,
  `request_text` varchar(500) NOT NULL,
  `response_text` varchar(500) NOT NULL,
  `permission_text` varchar(255) NOT NULL,
  `status_text` varchar(64) NOT NULL,
  `sort_order` int(11) NOT NULL DEFAULT '0',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_extension_endpoint` (`module_key`,`method`,`path`),
  KEY `idx_extension_endpoint_module` (`module_key`,`sort_order`)
) ENGINE=InnoDB AUTO_INCREMENT=12 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='扩展模块接口清单';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `face_auth_log`
--

DROP TABLE IF EXISTS `face_auth_log`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `face_auth_log` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `user_id` bigint(20) DEFAULT NULL,
  `success` tinyint(4) NOT NULL,
  `similarity_score` decimal(8,6) DEFAULT NULL,
  `liveness_passed` tinyint(4) DEFAULT NULL,
  `failure_reason` varchar(255) DEFAULT NULL,
  `ip_address` varchar(64) DEFAULT NULL,
  `user_agent` varchar(500) DEFAULT NULL,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_face_auth_log_user_time` (`user_id`,`created_at`),
  KEY `idx_face_auth_log_success_time` (`success`,`created_at`)
) ENGINE=InnoDB AUTO_INCREMENT=2076908070033698819 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='管理员人脸认证日志';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `file_resource`
--

DROP TABLE IF EXISTS `file_resource`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `file_resource` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '文件ID',
  `file_name` varchar(255) NOT NULL COMMENT '文件名',
  `file_type` varchar(64) NOT NULL COMMENT '文件类型',
  `file_size` bigint(20) NOT NULL COMMENT '文件大小',
  `file_path` varchar(500) NOT NULL COMMENT '文件路径',
  `uploader_id` bigint(20) DEFAULT NULL COMMENT '上传人',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  KEY `idx_file_uploader` (`uploader_id`,`created_at`)
) ENGINE=InnoDB AUTO_INCREMENT=500 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='文件资源表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `hygiene_rectification`
--

DROP TABLE IF EXISTS `hygiene_rectification`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `hygiene_rectification` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `task_no` varchar(64) NOT NULL,
  `schedule_id` bigint(20) NOT NULL,
  `owner_id` bigint(20) NOT NULL,
  `description` varchar(1000) NOT NULL,
  `deadline` date NOT NULL,
  `status` varchar(32) NOT NULL DEFAULT 'pending',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `created_by` bigint(20) DEFAULT NULL,
  `deleted` tinyint(4) NOT NULL DEFAULT '0',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_hygiene_rectification_no` (`task_no`),
  KEY `idx_hygiene_rectification_owner` (`owner_id`,`status`)
) ENGINE=InnoDB AUTO_INCREMENT=2 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='卫生整改任务';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `hygiene_score`
--

DROP TABLE IF EXISTS `hygiene_score`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `hygiene_score` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `schedule_id` bigint(20) NOT NULL,
  `inspector_id` bigint(20) NOT NULL,
  `score` decimal(5,2) NOT NULL,
  `comment` varchar(1000) DEFAULT NULL,
  `result` varchar(32) NOT NULL,
  `scored_at` datetime NOT NULL,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `created_by` bigint(20) DEFAULT NULL,
  `deleted` tinyint(4) NOT NULL DEFAULT '0',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_hygiene_score_schedule` (`schedule_id`)
) ENGINE=InnoDB AUTO_INCREMENT=3 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='卫生检查评分';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `inspection_application`
--

DROP TABLE IF EXISTS `inspection_application`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `inspection_application` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '送检申请ID',
  `application_no` varchar(64) DEFAULT NULL COMMENT '申请编号',
  `sample_id` bigint(20) NOT NULL COMMENT '样品ID',
  `applicant_id` bigint(20) NOT NULL COMMENT '申请人',
  `test_item` varchar(255) NOT NULL COMMENT '检测项目',
  `description` varchar(500) DEFAULT NULL COMMENT '申请说明',
  `status` varchar(32) NOT NULL DEFAULT 'pending' COMMENT '状态',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `created_by` bigint(20) DEFAULT NULL COMMENT '创建人',
  `updated_by` bigint(20) DEFAULT NULL COMMENT '更新人',
  `deleted` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除',
  PRIMARY KEY (`id`),
  KEY `idx_inspection_sample` (`sample_id`),
  KEY `idx_inspection_applicant` (`applicant_id`,`status`)
) ENGINE=InnoDB AUTO_INCREMENT=3 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='送检申请表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `inspection_report`
--

DROP TABLE IF EXISTS `inspection_report`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `inspection_report` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '检测报告ID',
  `application_id` bigint(20) NOT NULL COMMENT '送检申请ID',
  `report_no` varchar(64) NOT NULL COMMENT '报告编号',
  `conclusion` text COMMENT '检测结论',
  `attachment_url` varchar(500) DEFAULT NULL COMMENT '附件路径',
  `file_id` bigint(20) DEFAULT NULL COMMENT '报告文件ID',
  `version` int(11) NOT NULL DEFAULT '1' COMMENT '版本',
  `status` varchar(32) NOT NULL DEFAULT 'archived' COMMENT '状态',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `created_by` bigint(20) DEFAULT NULL COMMENT '创建人',
  `updated_by` bigint(20) DEFAULT NULL COMMENT '更新人',
  `deleted` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_inspection_report_no` (`report_no`),
  KEY `idx_inspection_report_application` (`application_id`)
) ENGINE=InnoDB AUTO_INCREMENT=2 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='检测报告表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `inspection_task`
--

DROP TABLE IF EXISTS `inspection_task`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `inspection_task` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '检测任务ID',
  `task_no` varchar(64) NOT NULL COMMENT '任务编号',
  `application_id` bigint(20) NOT NULL COMMENT '送检申请ID',
  `sample_id` bigint(20) NOT NULL COMMENT '样品ID',
  `assignee_id` bigint(20) DEFAULT NULL COMMENT '检测人员ID',
  `schedule_date` date DEFAULT NULL COMMENT '排期日期',
  `result` text COMMENT '检测结果',
  `status` varchar(32) NOT NULL DEFAULT 'pending' COMMENT 'pending/assigned/in_progress/completed',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `created_by` bigint(20) DEFAULT NULL,
  `updated_by` bigint(20) DEFAULT NULL,
  `deleted` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_inspection_task_no` (`task_no`),
  KEY `idx_inspection_task_app` (`application_id`),
  KEY `idx_inspection_task_assignee` (`assignee_id`,`status`)
) ENGINE=InnoDB AUTO_INCREMENT=2 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='检测任务表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `iot_device`
--

DROP TABLE IF EXISTS `iot_device`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `iot_device` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT 'IoT设备ID',
  `room_id` bigint(20) NOT NULL COMMENT '房间ID',
  `device_code` varchar(64) NOT NULL COMMENT '设备编码',
  `device_secret` varchar(128) NOT NULL COMMENT '上报密钥',
  `sensor_type` varchar(64) NOT NULL COMMENT '传感器类型',
  `status` varchar(32) NOT NULL DEFAULT 'online' COMMENT '状态',
  `last_seen_at` datetime DEFAULT NULL COMMENT '最近上报时间',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `created_by` bigint(20) DEFAULT NULL COMMENT '创建人',
  `updated_by` bigint(20) DEFAULT NULL COMMENT '更新人',
  `deleted` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_iot_device_code` (`device_code`),
  KEY `idx_iot_room_type` (`room_id`,`sensor_type`,`status`)
) ENGINE=InnoDB AUTO_INCREMENT=4 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='物联网设备表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `knowledge_chunk`
--

DROP TABLE IF EXISTS `knowledge_chunk`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `knowledge_chunk` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `document_id` bigint(20) NOT NULL,
  `content` text NOT NULL,
  `embedding` text,
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_knowledge_chunk_document` (`document_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `knowledge_document`
--

DROP TABLE IF EXISTS `knowledge_document`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `knowledge_document` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `title` varchar(255) NOT NULL,
  `type` varchar(32) NOT NULL,
  `content` longtext,
  `file_path` varchar(500) DEFAULT NULL,
  `status` varchar(20) NOT NULL DEFAULT 'ENABLED',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_knowledge_document_type_status` (`type`,`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `lab_equipment`
--

DROP TABLE IF EXISTS `lab_equipment`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `lab_equipment` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '设备ID',
  `room_id` bigint(20) NOT NULL COMMENT '所属房间',
  `asset_no` varchar(64) NOT NULL COMMENT '资产编号',
  `name` varchar(128) NOT NULL COMMENT '设备名称',
  `equipment_type` varchar(64) NOT NULL COMMENT '设备类型',
  `model` varchar(128) DEFAULT NULL COMMENT '型号',
  `status` varchar(32) NOT NULL DEFAULT 'available' COMMENT '状态',
  `purchase_date` date DEFAULT NULL COMMENT '采购日期',
  `price` decimal(12,2) DEFAULT NULL COMMENT '价格',
  `high_value` tinyint(4) NOT NULL DEFAULT '0' COMMENT '是否高价值设备',
  `manager_id` bigint(20) DEFAULT NULL COMMENT '管理员',
  `qr_token` varchar(64) DEFAULT NULL COMMENT '二维码唯一访问标识',
  `qrcode_url` varchar(255) DEFAULT NULL COMMENT '二维码地址',
  `qr_image` varchar(255) DEFAULT NULL COMMENT '二维码图片地址',
  `image_file_id` bigint(20) DEFAULT NULL COMMENT '设备图片文件ID',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `created_by` bigint(20) DEFAULT NULL COMMENT '创建人',
  `updated_by` bigint(20) DEFAULT NULL COMMENT '更新人',
  `deleted` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_equipment_asset_no` (`asset_no`),
  UNIQUE KEY `uk_equipment_qr_token` (`qr_token`),
  KEY `idx_equipment_room_status` (`room_id`,`status`),
  KEY `idx_equipment_type` (`equipment_type`)
) ENGINE=InnoDB AUTO_INCREMENT=2341 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='设备表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `lab_room`
--

DROP TABLE IF EXISTS `lab_room`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `lab_room` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '房间ID',
  `room_code` varchar(64) NOT NULL COMMENT '房间编号',
  `name` varchar(128) NOT NULL COMMENT '房间名称',
  `location` varchar(255) NOT NULL COMMENT '位置',
  `capacity` int(11) NOT NULL COMMENT '容量',
  `risk_level` varchar(32) NOT NULL DEFAULT 'normal' COMMENT '风险等级',
  `manager_id` bigint(20) DEFAULT NULL COMMENT '负责人',
  `open_status` varchar(32) NOT NULL DEFAULT 'open' COMMENT '开放状态',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `created_by` bigint(20) DEFAULT NULL COMMENT '创建人',
  `updated_by` bigint(20) DEFAULT NULL COMMENT '更新人',
  `deleted` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除',
  `laboratory_type` varchar(32) NOT NULL DEFAULT 'OTHER' COMMENT '实验室类型',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_lab_room_code` (`room_code`),
  KEY `idx_lab_room_status` (`open_status`,`risk_level`),
  KEY `idx_lab_room_type` (`laboratory_type`,`deleted`)
) ENGINE=InnoDB AUTO_INCREMENT=1759 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='实验室房间表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `lab_station`
--

DROP TABLE IF EXISTS `lab_station`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `lab_station` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '工位ID',
  `room_id` bigint(20) NOT NULL COMMENT '房间ID',
  `station_code` varchar(64) NOT NULL COMMENT '工位编号',
  `status` varchar(32) NOT NULL DEFAULT 'available' COMMENT '状态',
  `remark` varchar(255) DEFAULT NULL COMMENT '备注',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `created_by` bigint(20) DEFAULT NULL COMMENT '创建人',
  `updated_by` bigint(20) DEFAULT NULL COMMENT '更新人',
  `deleted` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_station_room_code` (`room_id`,`station_code`),
  KEY `idx_lab_station_room` (`room_id`)
) ENGINE=InnoDB AUTO_INCREMENT=20 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='实验工位表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `laboratory_map`
--

DROP TABLE IF EXISTS `laboratory_map`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `laboratory_map` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `building_id` varchar(64) NOT NULL,
  `floor` varchar(32) NOT NULL,
  `laboratory_id` bigint(20) NOT NULL,
  `coordinate_x` decimal(8,2) NOT NULL,
  `coordinate_y` decimal(8,2) NOT NULL,
  `width` decimal(8,2) NOT NULL,
  `height` decimal(8,2) NOT NULL,
  `status` varchar(20) NOT NULL DEFAULT 'ENABLED',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_map_lab` (`laboratory_id`),
  KEY `idx_map_building_floor` (`building_id`,`floor`,`status`)
) ENGINE=InnoDB AUTO_INCREMENT=4 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='实验室二维地图坐标';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `laboratory_model`
--

DROP TABLE IF EXISTS `laboratory_model`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `laboratory_model` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `laboratory_id` bigint(20) NOT NULL,
  `model_url` varchar(500) DEFAULT NULL,
  `thumbnail` varchar(500) DEFAULT NULL,
  `coordinate` text,
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_laboratory_model` (`laboratory_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `laboratory_occupancy_record`
--

DROP TABLE IF EXISTS `laboratory_occupancy_record`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `laboratory_occupancy_record` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `laboratory_id` bigint(20) NOT NULL,
  `occupancy_status` varchar(20) NOT NULL,
  `source` varchar(20) NOT NULL,
  `people_count` int(11) DEFAULT NULL,
  `record_time` datetime NOT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_occupancy_lab_time` (`laboratory_id`,`record_time`)
) ENGINE=InnoDB AUTO_INCREMENT=4 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='实验室占用状态事实记录';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `maintenance_order`
--

DROP TABLE IF EXISTS `maintenance_order`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `maintenance_order` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '维保工单ID',
  `order_no` varchar(64) NOT NULL COMMENT '工单编号',
  `equipment_id` bigint(20) NOT NULL COMMENT '设备ID',
  `fault_desc` varchar(1000) NOT NULL COMMENT '故障描述',
  `priority` varchar(32) NOT NULL DEFAULT 'normal' COMMENT '优先级',
  `status` varchar(32) NOT NULL DEFAULT 'pending' COMMENT '状态',
  `handler_id` bigint(20) DEFAULT NULL COMMENT '处理人',
  `closed_at` datetime DEFAULT NULL COMMENT '关闭时间',
  `result` varchar(1000) DEFAULT NULL COMMENT '处理结果',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `created_by` bigint(20) DEFAULT NULL COMMENT '创建人',
  `updated_by` bigint(20) DEFAULT NULL COMMENT '更新人',
  `deleted` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_maintenance_order_no` (`order_no`),
  KEY `idx_maintenance_equipment` (`equipment_id`,`status`)
) ENGINE=InnoDB AUTO_INCREMENT=4 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='维保工单表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `material_apply`
--

DROP TABLE IF EXISTS `material_apply`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `material_apply` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '领用申请ID',
  `apply_no` varchar(64) NOT NULL COMMENT '申请编号',
  `material_id` bigint(20) NOT NULL COMMENT '物品ID',
  `applicant_id` bigint(20) NOT NULL COMMENT '申请人',
  `quantity` decimal(12,2) NOT NULL COMMENT '申请数量',
  `purpose` varchar(500) NOT NULL COMMENT '用途',
  `status` varchar(32) NOT NULL DEFAULT 'pending' COMMENT '状态',
  `approve_user_id` bigint(20) DEFAULT NULL COMMENT '审批人',
  `approve_time` datetime DEFAULT NULL COMMENT '审批时间',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `created_by` bigint(20) DEFAULT NULL COMMENT '创建人',
  `updated_by` bigint(20) DEFAULT NULL COMMENT '更新人',
  `deleted` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_material_apply_no` (`apply_no`),
  KEY `idx_material_apply_applicant` (`applicant_id`,`status`),
  KEY `idx_material_apply_material` (`material_id`,`status`)
) ENGINE=InnoDB AUTO_INCREMENT=16 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='耗材领用申请表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `material_batch`
--

DROP TABLE IF EXISTS `material_batch`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `material_batch` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '批次ID',
  `material_id` bigint(20) NOT NULL COMMENT '物品ID',
  `batch_no` varchar(64) NOT NULL COMMENT '批次号',
  `quantity` decimal(12,2) NOT NULL DEFAULT '0.00' COMMENT '当前数量',
  `expire_date` date DEFAULT NULL COMMENT '有效期',
  `storage_location` varchar(128) DEFAULT NULL COMMENT '存放位置',
  `status` varchar(32) NOT NULL DEFAULT 'normal' COMMENT '状态',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `created_by` bigint(20) DEFAULT NULL COMMENT '创建人',
  `updated_by` bigint(20) DEFAULT NULL COMMENT '更新人',
  `deleted` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_material_batch` (`material_id`,`batch_no`),
  KEY `idx_material_batch_expire` (`expire_date`,`status`)
) ENGINE=InnoDB AUTO_INCREMENT=22 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='耗材批次表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `material_item`
--

DROP TABLE IF EXISTS `material_item`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `material_item` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '物品ID',
  `material_code` varchar(64) NOT NULL COMMENT '物品编号',
  `name` varchar(128) NOT NULL COMMENT '名称',
  `category` varchar(64) NOT NULL COMMENT '类别',
  `danger_level` varchar(32) NOT NULL DEFAULT 'normal' COMMENT '危险等级',
  `unit` varchar(32) NOT NULL COMMENT '单位',
  `warning_stock` decimal(12,2) NOT NULL DEFAULT '0.00' COMMENT '预警库存',
  `status` varchar(32) NOT NULL DEFAULT 'enabled' COMMENT '状态',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `created_by` bigint(20) DEFAULT NULL COMMENT '创建人',
  `updated_by` bigint(20) DEFAULT NULL COMMENT '更新人',
  `deleted` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_material_code` (`material_code`),
  KEY `idx_material_category` (`category`,`danger_level`,`status`)
) ENGINE=InnoDB AUTO_INCREMENT=19 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='耗材药剂表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `message_notice`
--

DROP TABLE IF EXISTS `message_notice`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `message_notice` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '消息ID',
  `receiver_id` bigint(20) NOT NULL COMMENT '接收人',
  `title` varchar(128) NOT NULL COMMENT '标题',
  `content` varchar(1000) NOT NULL COMMENT '内容',
  `notice_type` varchar(64) NOT NULL COMMENT '消息类型',
  `related_biz_type` varchar(64) DEFAULT NULL COMMENT '关联业务类型',
  `related_biz_id` bigint(20) DEFAULT NULL COMMENT '关联业务ID',
  `action_url` varchar(255) DEFAULT NULL COMMENT '跳转地址',
  `start_time` datetime DEFAULT NULL COMMENT '生效开始时间',
  `end_time` datetime DEFAULT NULL COMMENT '生效结束时间',
  `status` varchar(32) NOT NULL DEFAULT 'active' COMMENT '通知状态',
  `read_flag` tinyint(4) NOT NULL DEFAULT '0' COMMENT '是否已读',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  KEY `idx_notice_receiver` (`receiver_id`,`read_flag`,`created_at`),
  KEY `idx_notice_biz` (`notice_type`,`related_biz_type`,`related_biz_id`,`status`)
) ENGINE=InnoDB AUTO_INCREMENT=15 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='消息通知表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `metric_snapshot`
--

DROP TABLE IF EXISTS `metric_snapshot`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `metric_snapshot` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '指标快照ID',
  `metric_id` bigint(20) NOT NULL COMMENT '指标ID',
  `target_type` varchar(32) NOT NULL COMMENT '对象类型',
  `target_id` bigint(20) NOT NULL DEFAULT '0' COMMENT '对象ID，0表示整体',
  `metric_value` decimal(12,4) NOT NULL COMMENT '指标值',
  `snapshot_date` date NOT NULL COMMENT '统计日期',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_metric_snapshot` (`metric_id`,`target_type`,`target_id`,`snapshot_date`),
  KEY `idx_metric_snapshot_date` (`snapshot_date`)
) ENGINE=InnoDB AUTO_INCREMENT=5 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='指标快照表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `monitor_feature_record`
--

DROP TABLE IF EXISTS `monitor_feature_record`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `monitor_feature_record` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `target_type` varchar(20) NOT NULL,
  `target_id` bigint(20) NOT NULL,
  `feature_code` varchar(64) NOT NULL,
  `feature_value` decimal(18,6) NOT NULL,
  `feature_time` datetime NOT NULL,
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_feature_target_time` (`target_type`,`target_id`,`feature_time`),
  KEY `idx_feature_code_time` (`feature_code`,`feature_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `monitor_history_data`
--

DROP TABLE IF EXISTS `monitor_history_data`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `monitor_history_data` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `point_id` bigint(20) NOT NULL,
  `laboratory_id` bigint(20) NOT NULL,
  `device_id` bigint(20) DEFAULT NULL,
  `metric_code` varchar(64) NOT NULL,
  `metric_value` decimal(14,4) NOT NULL,
  `data_status` varchar(20) NOT NULL,
  `collect_time` datetime NOT NULL,
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_history_point_metric_time` (`point_id`,`metric_code`,`collect_time`),
  KEY `idx_history_lab_time` (`laboratory_id`,`collect_time`),
  KEY `idx_history_device_time` (`device_id`,`collect_time`)
) ENGINE=InnoDB AUTO_INCREMENT=13105 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='历史监测数据';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `monitor_maintenance_reminder`
--

DROP TABLE IF EXISTS `monitor_maintenance_reminder`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `monitor_maintenance_reminder` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `device_id` bigint(20) NOT NULL,
  `laboratory_id` bigint(20) NOT NULL,
  `health_score` int(11) DEFAULT NULL,
  `reason` varchar(500) NOT NULL,
  `suggested_date` date NOT NULL,
  `priority` varchar(20) NOT NULL,
  `status` varchar(20) NOT NULL DEFAULT 'PENDING',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_reminder_open` (`device_id`,`reason`,`status`),
  KEY `idx_reminder_status_priority` (`status`,`priority`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='监控维护提醒';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `monitor_metric`
--

DROP TABLE IF EXISTS `monitor_metric`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `monitor_metric` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `metric_code` varchar(64) NOT NULL,
  `metric_name` varchar(128) NOT NULL,
  `metric_unit` varchar(32) NOT NULL,
  `metric_type` varchar(32) NOT NULL DEFAULT 'ENVIRONMENT',
  `normal_min` decimal(14,4) DEFAULT NULL,
  `normal_max` decimal(14,4) DEFAULT NULL,
  `description` varchar(500) DEFAULT NULL,
  `status` varchar(20) NOT NULL DEFAULT 'ENABLED',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `metric_code` (`metric_code`)
) ENGINE=InnoDB AUTO_INCREMENT=10 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='监测指标定义';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `monitor_point`
--

DROP TABLE IF EXISTS `monitor_point`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `monitor_point` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `point_code` varchar(64) NOT NULL,
  `point_name` varchar(128) NOT NULL,
  `laboratory_id` bigint(20) NOT NULL,
  `device_id` bigint(20) DEFAULT NULL,
  `metric_id` bigint(20) NOT NULL,
  `collection_interval` int(11) NOT NULL DEFAULT '10',
  `offline_timeout` int(11) NOT NULL DEFAULT '120',
  `status` varchar(20) NOT NULL DEFAULT 'ENABLED',
  `last_report_time` datetime DEFAULT NULL,
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `point_code` (`point_code`),
  KEY `idx_mp_lab` (`laboratory_id`,`status`),
  KEY `idx_mp_device` (`device_id`,`status`),
  KEY `idx_mp_metric` (`metric_id`)
) ENGINE=InnoDB AUTO_INCREMENT=14 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='监测点';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `monitor_realtime_data`
--

DROP TABLE IF EXISTS `monitor_realtime_data`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `monitor_realtime_data` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `point_id` bigint(20) NOT NULL,
  `metric_code` varchar(64) NOT NULL,
  `metric_value` decimal(14,4) NOT NULL,
  `data_status` varchar(20) NOT NULL,
  `collect_time` datetime NOT NULL,
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_realtime_point_metric` (`point_id`,`metric_code`),
  KEY `idx_realtime_collect` (`collect_time`)
) ENGINE=InnoDB AUTO_INCREMENT=14 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='实时监测最新值';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `monitor_setting`
--

DROP TABLE IF EXISTS `monitor_setting`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `monitor_setting` (
  `setting_key` varchar(128) NOT NULL,
  `setting_value` varchar(500) NOT NULL,
  `description` varchar(500) DEFAULT NULL,
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`setting_key`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='监控任务配置';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `monitor_task_log`
--

DROP TABLE IF EXISTS `monitor_task_log`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `monitor_task_log` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `task_name` varchar(128) NOT NULL,
  `status` varchar(20) NOT NULL,
  `start_time` datetime NOT NULL,
  `end_time` datetime DEFAULT NULL,
  `error_message` varchar(2000) DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_task_log_name_time` (`task_name`,`start_time`)
) ENGINE=InnoDB AUTO_INCREMENT=978 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='监控定时任务日志';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `operation_log`
--

DROP TABLE IF EXISTS `operation_log`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `operation_log` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '操作日志ID',
  `audit_no` varchar(64) DEFAULT NULL,
  `module` varchar(64) NOT NULL COMMENT '模块',
  `biz_type` varchar(64) DEFAULT NULL,
  `biz_id` bigint(20) DEFAULT NULL COMMENT '业务ID',
  `action` varchar(64) NOT NULL COMMENT '操作',
  `operation_name` varchar(128) DEFAULT NULL,
  `operation_type` varchar(32) DEFAULT NULL,
  `operator_id` bigint(20) DEFAULT NULL COMMENT '操作人',
  `operator_username` varchar(64) DEFAULT NULL,
  `operator_real_name` varchar(128) DEFAULT NULL,
  `operator_roles` varchar(1000) DEFAULT NULL,
  `detail` varchar(1000) DEFAULT NULL COMMENT '详情',
  `request_method` varchar(16) DEFAULT NULL,
  `request_uri` varchar(500) DEFAULT NULL,
  `controller_method` varchar(255) DEFAULT NULL,
  `request_params` text,
  `response_summary` text,
  `change_summary` text,
  `client_ip` varchar(64) DEFAULT NULL,
  `user_agent` varchar(500) DEFAULT NULL,
  `trace_id` varchar(64) DEFAULT NULL,
  `success` tinyint(4) DEFAULT NULL,
  `http_status` int(11) DEFAULT NULL,
  `business_code` int(11) DEFAULT NULL,
  `error_type` varchar(255) DEFAULT NULL,
  `error_message` varchar(1000) DEFAULT NULL,
  `cost_ms` int(11) DEFAULT NULL,
  `source` varchar(32) DEFAULT NULL,
  `service_name` varchar(128) DEFAULT NULL,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  KEY `idx_operation_module_biz` (`module`,`biz_id`),
  KEY `idx_operation_operator` (`operator_id`,`created_at`)
) ENGINE=InnoDB AUTO_INCREMENT=3073 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='操作日志表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `panorama_hotspot`
--

DROP TABLE IF EXISTS `panorama_hotspot`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `panorama_hotspot` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '热点ID',
  `scene_id` bigint(20) NOT NULL COMMENT '场景ID',
  `name` varchar(128) NOT NULL COMMENT '热点名称',
  `x` decimal(10,4) NOT NULL COMMENT 'X坐标',
  `y` decimal(10,4) NOT NULL COMMENT 'Y坐标',
  `z` decimal(10,4) NOT NULL DEFAULT '0.0000' COMMENT '3D z coordinate',
  `target_type` varchar(32) NOT NULL COMMENT '关联类型',
  `target_id` bigint(20) DEFAULT NULL COMMENT '关联ID',
  `description` varchar(500) DEFAULT NULL COMMENT 'hotspot description',
  `model_type` varchar(64) DEFAULT NULL COMMENT '3D model type',
  `object_name` varchar(255) DEFAULT NULL COMMENT 'GLB模型中的Three.js Object名称',
  `position_json` json DEFAULT NULL COMMENT '3D position, rotation and scale config',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `created_by` bigint(20) DEFAULT NULL COMMENT '创建人',
  `updated_by` bigint(20) DEFAULT NULL COMMENT '更新人',
  `deleted` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除',
  PRIMARY KEY (`id`),
  KEY `idx_panorama_hotspot_scene` (`scene_id`)
) ENGINE=InnoDB AUTO_INCREMENT=18 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='全景热点表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `panorama_scene`
--

DROP TABLE IF EXISTS `panorama_scene`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `panorama_scene` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '全景场景ID',
  `room_id` bigint(20) NOT NULL COMMENT '房间ID',
  `title` varchar(128) NOT NULL COMMENT '标题',
  `resource_url` varchar(500) NOT NULL COMMENT '资源地址',
  `visibility` varchar(32) NOT NULL DEFAULT 'private' COMMENT '可见范围',
  `status` varchar(32) NOT NULL DEFAULT 'enabled' COMMENT '状态',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `created_by` bigint(20) DEFAULT NULL COMMENT '创建人',
  `updated_by` bigint(20) DEFAULT NULL COMMENT '更新人',
  `deleted` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除',
  PRIMARY KEY (`id`),
  KEY `idx_panorama_room` (`room_id`,`status`)
) ENGINE=InnoDB AUTO_INCREMENT=387 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='全景场景表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `recommendation`
--

DROP TABLE IF EXISTS `recommendation`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `recommendation` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `target_type` varchar(32) NOT NULL,
  `target_id` bigint(20) NOT NULL DEFAULT '0',
  `problem` varchar(1000) NOT NULL,
  `suggestion` varchar(1000) NOT NULL,
  `priority` varchar(20) NOT NULL,
  `status` varchar(20) NOT NULL DEFAULT 'PENDING',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_recommendation_target` (`target_type`,`target_id`,`status`),
  KEY `idx_recommendation_priority` (`priority`,`status`)
) ENGINE=InnoDB AUTO_INCREMENT=3 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='规则化优化建议';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `rectification_task`
--

DROP TABLE IF EXISTS `rectification_task`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `rectification_task` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '整改任务ID',
  `task_no` varchar(64) NOT NULL COMMENT '任务编号',
  `event_id` bigint(20) NOT NULL COMMENT '安全事件ID',
  `owner_id` bigint(20) NOT NULL COMMENT '责任人',
  `deadline` datetime NOT NULL COMMENT '截止时间',
  `result` varchar(1000) DEFAULT NULL COMMENT '整改结果',
  `evidence_file_id` bigint(20) DEFAULT NULL COMMENT '凭证附件',
  `status` varchar(32) NOT NULL DEFAULT 'pending' COMMENT '状态',
  `review_user_id` bigint(20) DEFAULT NULL COMMENT '复核人',
  `review_comment` varchar(500) DEFAULT NULL COMMENT '复核意见',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `created_by` bigint(20) DEFAULT NULL COMMENT '创建人',
  `updated_by` bigint(20) DEFAULT NULL COMMENT '更新人',
  `deleted` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_rectification_task_no` (`task_no`),
  KEY `idx_rectification_event` (`event_id`),
  KEY `idx_rectification_owner_status` (`owner_id`,`status`),
  KEY `idx_rectification_deadline` (`deadline`,`status`)
) ENGINE=InnoDB AUTO_INCREMENT=3 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='整改任务表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `research_activity`
--

DROP TABLE IF EXISTS `research_activity`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `research_activity` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '科研活动ID',
  `activity_no` varchar(64) NOT NULL COMMENT 'research activity no',
  `project_id` bigint(20) NOT NULL COMMENT '项目ID',
  `title` varchar(128) NOT NULL COMMENT '活动标题',
  `start_time` datetime NOT NULL COMMENT '开始时间',
  `end_time` datetime NOT NULL COMMENT '结束时间',
  `status` varchar(32) NOT NULL DEFAULT 'pending' COMMENT '状态',
  `approve_user_id` bigint(20) DEFAULT NULL COMMENT 'approve user',
  `approve_time` datetime DEFAULT NULL COMMENT 'approve time',
  `approve_comment` varchar(500) DEFAULT NULL COMMENT 'approve comment',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `created_by` bigint(20) DEFAULT NULL COMMENT '创建人',
  `updated_by` bigint(20) DEFAULT NULL COMMENT '更新人',
  `deleted` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_research_activity_no` (`activity_no`),
  KEY `idx_research_activity_project` (`project_id`,`status`)
) ENGINE=InnoDB AUTO_INCREMENT=9 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='科研活动表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `research_minutes`
--

DROP TABLE IF EXISTS `research_minutes`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `research_minutes` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT 'research minutes ID',
  `activity_id` bigint(20) NOT NULL COMMENT 'research activity ID',
  `title` varchar(128) NOT NULL COMMENT 'minutes title',
  `content` text NOT NULL COMMENT 'minutes content',
  `file_id` bigint(20) DEFAULT NULL COMMENT 'attachment file ID',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT 'created time',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT 'updated time',
  `created_by` bigint(20) DEFAULT NULL COMMENT 'created by',
  `updated_by` bigint(20) DEFAULT NULL COMMENT 'updated by',
  `deleted` tinyint(4) NOT NULL DEFAULT '0' COMMENT 'deleted',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_research_minutes_activity` (`activity_id`),
  KEY `idx_research_minutes_created` (`created_at`)
) ENGINE=InnoDB AUTO_INCREMENT=6 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='research meeting minutes table';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `research_output`
--

DROP TABLE IF EXISTS `research_output`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `research_output` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT 'research output ID',
  `output_no` varchar(64) NOT NULL COMMENT 'output no',
  `project_id` bigint(20) NOT NULL COMMENT 'project ID',
  `title` varchar(128) NOT NULL COMMENT 'output title',
  `output_type` varchar(64) NOT NULL DEFAULT 'report' COMMENT 'output type',
  `file_id` bigint(20) DEFAULT NULL COMMENT 'file ID',
  `status` varchar(32) NOT NULL DEFAULT 'archived' COMMENT 'status',
  `archived_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT 'archived time',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT 'created time',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT 'updated time',
  `created_by` bigint(20) DEFAULT NULL COMMENT 'created by',
  `updated_by` bigint(20) DEFAULT NULL COMMENT 'updated by',
  `deleted` tinyint(4) NOT NULL DEFAULT '0' COMMENT 'deleted',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_research_output_no` (`output_no`),
  KEY `idx_research_output_project` (`project_id`,`status`)
) ENGINE=InnoDB AUTO_INCREMENT=5 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='research output table';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `research_project`
--

DROP TABLE IF EXISTS `research_project`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `research_project` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '科研项目ID',
  `project_no` varchar(64) NOT NULL COMMENT '项目编号',
  `name` varchar(128) NOT NULL COMMENT '项目名称',
  `leader_id` bigint(20) NOT NULL COMMENT '负责人',
  `start_date` date DEFAULT NULL COMMENT '开始日期',
  `end_date` date DEFAULT NULL COMMENT '结束日期',
  `status` varchar(32) NOT NULL DEFAULT 'active' COMMENT '状态',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `created_by` bigint(20) DEFAULT NULL COMMENT '创建人',
  `updated_by` bigint(20) DEFAULT NULL COMMENT '更新人',
  `deleted` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_research_project_no` (`project_no`),
  KEY `idx_research_project_leader` (`leader_id`,`status`)
) ENGINE=InnoDB AUTO_INCREMENT=5 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='科研项目表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `reservation_equipment`
--

DROP TABLE IF EXISTS `reservation_equipment`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `reservation_equipment` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '预约设备关联ID',
  `reservation_id` bigint(20) NOT NULL COMMENT '教学预约ID',
  `equipment_id` bigint(20) NOT NULL COMMENT '设备资产ID',
  `quantity` int(11) NOT NULL DEFAULT '1' COMMENT '预约数量',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `created_by` bigint(20) DEFAULT NULL COMMENT '创建人',
  `updated_by` bigint(20) DEFAULT NULL COMMENT '更新人',
  `deleted` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_reservation_equipment` (`reservation_id`,`equipment_id`),
  KEY `idx_reservation_equipment_asset` (`equipment_id`,`reservation_id`,`deleted`)
) ENGINE=InnoDB AUTO_INCREMENT=736 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='教学预约设备需求表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `room_reservation`
--

DROP TABLE IF EXISTS `room_reservation`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `room_reservation` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '预约ID',
  `reservation_no` varchar(64) NOT NULL COMMENT '预约编号',
  `room_id` bigint(20) NOT NULL COMMENT '房间ID',
  `applicant_id` bigint(20) NOT NULL COMMENT '申请人',
  `purpose` varchar(500) NOT NULL COMMENT '用途',
  `start_time` datetime NOT NULL COMMENT '开始时间',
  `end_time` datetime NOT NULL COMMENT '结束时间',
  `participant_count` int(11) NOT NULL DEFAULT '1' COMMENT '使用人数',
  `status` varchar(32) NOT NULL DEFAULT 'pending' COMMENT '状态',
  `approve_user_id` bigint(20) DEFAULT NULL COMMENT '审批人',
  `approve_time` datetime DEFAULT NULL COMMENT '审批时间',
  `reject_reason` varchar(500) DEFAULT NULL COMMENT '驳回原因',
  `cancel_reason` varchar(500) DEFAULT NULL COMMENT '取消原因',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `created_by` bigint(20) DEFAULT NULL COMMENT '创建人',
  `updated_by` bigint(20) DEFAULT NULL COMMENT '更新人',
  `deleted` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_room_reservation_no` (`reservation_no`),
  KEY `idx_reservation_room_time` (`room_id`,`start_time`,`end_time`,`status`),
  KEY `idx_reservation_applicant` (`applicant_id`,`status`)
) ENGINE=InnoDB AUTO_INCREMENT=697 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='场地预约表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `room_schedule`
--

DROP TABLE IF EXISTS `room_schedule`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `room_schedule` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '开放时段ID',
  `room_id` bigint(20) NOT NULL COMMENT '房间ID',
  `weekday` tinyint(4) NOT NULL COMMENT '星期几',
  `start_time` time NOT NULL COMMENT '开始时间',
  `end_time` time NOT NULL COMMENT '结束时间',
  `enabled` tinyint(4) NOT NULL DEFAULT '1' COMMENT '是否启用',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `created_by` bigint(20) DEFAULT NULL COMMENT '创建人',
  `updated_by` bigint(20) DEFAULT NULL COMMENT '更新人',
  `deleted` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除',
  PRIMARY KEY (`id`),
  KEY `idx_room_schedule_room_weekday` (`room_id`,`weekday`,`enabled`)
) ENGINE=InnoDB AUTO_INCREMENT=16 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='房间开放时段表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `safety_event`
--

DROP TABLE IF EXISTS `safety_event`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `safety_event` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '安全事件ID',
  `event_no` varchar(64) NOT NULL COMMENT '事件编号',
  `room_id` bigint(20) DEFAULT NULL COMMENT '房间ID',
  `event_type` varchar(64) NOT NULL COMMENT '事件类型',
  `level` varchar(32) NOT NULL COMMENT '等级',
  `source` varchar(32) NOT NULL COMMENT '来源',
  `description` varchar(1000) NOT NULL COMMENT '描述',
  `status` varchar(32) NOT NULL DEFAULT 'pending' COMMENT '状态',
  `reported_by` bigint(20) DEFAULT NULL COMMENT '上报人',
  `reported_at` datetime NOT NULL COMMENT '上报时间',
  `closed_at` datetime DEFAULT NULL COMMENT '关闭时间',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `created_by` bigint(20) DEFAULT NULL COMMENT '创建人',
  `updated_by` bigint(20) DEFAULT NULL COMMENT '更新人',
  `deleted` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_safety_event_no` (`event_no`),
  KEY `idx_safety_room_status` (`room_id`,`status`),
  KEY `idx_safety_level_status` (`level`,`status`)
) ENGINE=InnoDB AUTO_INCREMENT=9 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='安全事件表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `safety_training_commitment`
--

DROP TABLE IF EXISTS `safety_training_commitment`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `safety_training_commitment` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `material_id` bigint(20) NOT NULL,
  `user_id` bigint(20) NOT NULL,
  `pledge_text` varchar(1000) NOT NULL,
  `confirmed_at` datetime NOT NULL,
  `expires_at` date NOT NULL,
  `status` varchar(32) NOT NULL DEFAULT 'confirmed',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `created_by` bigint(20) DEFAULT NULL,
  `updated_by` bigint(20) DEFAULT NULL,
  `deleted` tinyint(4) NOT NULL DEFAULT '0',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_safety_commitment_user_material` (`material_id`,`user_id`),
  KEY `idx_safety_commitment_user` (`user_id`,`status`),
  KEY `idx_safety_commitment_expires` (`expires_at`,`status`)
) ENGINE=InnoDB AUTO_INCREMENT=5 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='安全培训承诺确认记录表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `safety_training_material`
--

DROP TABLE IF EXISTS `safety_training_material`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `safety_training_material` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `training_no` varchar(64) NOT NULL,
  `title` varchar(200) NOT NULL,
  `category` varchar(64) NOT NULL,
  `risk_level` varchar(32) NOT NULL DEFAULT 'general',
  `applicable_scope` varchar(255) DEFAULT NULL,
  `content` text NOT NULL,
  `source_url` varchar(500) DEFAULT NULL,
  `source_note` varchar(500) DEFAULT NULL,
  `required_minutes` int(11) NOT NULL DEFAULT '360',
  `valid_days` int(11) NOT NULL DEFAULT '180',
  `deadline` date DEFAULT NULL,
  `status` varchar(32) NOT NULL DEFAULT 'published',
  `published_at` datetime DEFAULT NULL,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `created_by` bigint(20) DEFAULT NULL,
  `updated_by` bigint(20) DEFAULT NULL,
  `deleted` tinyint(4) NOT NULL DEFAULT '0',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_safety_training_no` (`training_no`),
  KEY `idx_safety_training_status` (`status`,`published_at`)
) ENGINE=InnoDB AUTO_INCREMENT=6 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='安全培训资料表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `safety_training_progress`
--

DROP TABLE IF EXISTS `safety_training_progress`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `safety_training_progress` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `material_id` bigint(20) NOT NULL,
  `user_id` bigint(20) NOT NULL,
  `studied_minutes` int(11) NOT NULL DEFAULT '0',
  `last_studied_at` datetime DEFAULT NULL,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `created_by` bigint(20) DEFAULT NULL,
  `updated_by` bigint(20) DEFAULT NULL,
  `deleted` tinyint(4) NOT NULL DEFAULT '0',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_safety_progress_user_material` (`material_id`,`user_id`),
  KEY `idx_safety_progress_user` (`user_id`,`studied_minutes`)
) ENGINE=InnoDB AUTO_INCREMENT=3 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='安全学习时长进度表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `sample`
--

DROP TABLE IF EXISTS `sample`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sample` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '样品ID',
  `sample_no` varchar(64) NOT NULL COMMENT '样品编号',
  `owner_id` bigint(20) NOT NULL COMMENT '所属人',
  `name` varchar(128) NOT NULL COMMENT '样品名称',
  `type` varchar(64) NOT NULL COMMENT '样品类型',
  `inspection_item` varchar(255) DEFAULT NULL COMMENT '送检项目',
  `danger_level` varchar(32) DEFAULT NULL COMMENT '危险等级',
  `storage_condition` varchar(500) DEFAULT NULL COMMENT '保存条件',
  `experiment` varchar(255) DEFAULT NULL COMMENT '所属实验',
  `experiment_personnel` varchar(128) DEFAULT NULL COMMENT '实验人员',
  `lab_room` varchar(32) DEFAULT NULL COMMENT '实验室',
  `experiment_date` varchar(32) DEFAULT NULL COMMENT '实验日期',
  `image_url` varchar(1000) DEFAULT NULL COMMENT '样品图片路径',
  `secrecy_level` varchar(32) NOT NULL DEFAULT 'normal' COMMENT '涉密等级',
  `status` varchar(32) NOT NULL DEFAULT 'registered' COMMENT '状态',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `created_by` bigint(20) DEFAULT NULL COMMENT '创建人',
  `updated_by` bigint(20) DEFAULT NULL COMMENT '更新人',
  `deleted` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_sample_no` (`sample_no`),
  KEY `idx_sample_owner` (`owner_id`,`status`)
) ENGINE=InnoDB AUTO_INCREMENT=2 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='样品表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `score_history`
--

DROP TABLE IF EXISTS `score_history`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `score_history` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '成绩修改历史ID',
  `submission_id` bigint(20) NOT NULL COMMENT '实验提交ID',
  `task_id` bigint(20) NOT NULL COMMENT '实验任务ID',
  `student_id` bigint(20) NOT NULL COMMENT '学生用户ID',
  `old_score` decimal(5,2) DEFAULT NULL COMMENT '原成绩',
  `new_score` decimal(5,2) DEFAULT NULL COMMENT '新成绩',
  `old_review_comment` varchar(1000) DEFAULT NULL COMMENT '原评语',
  `new_review_comment` varchar(1000) DEFAULT NULL COMMENT '新评语',
  `reason` varchar(500) NOT NULL COMMENT '修改原因',
  `grade_version` int(11) NOT NULL DEFAULT '1' COMMENT '成绩版本',
  `changed_by` bigint(20) NOT NULL COMMENT '修改人',
  `changed_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '修改时间',
  `audit_no` varchar(64) DEFAULT NULL COMMENT '操作审计编号',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `created_by` bigint(20) DEFAULT NULL COMMENT '创建人',
  `updated_by` bigint(20) DEFAULT NULL COMMENT '更新人',
  `deleted` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除',
  PRIMARY KEY (`id`),
  KEY `idx_score_history_submission` (`submission_id`,`changed_at`),
  KEY `idx_score_history_task_student` (`task_id`,`student_id`),
  KEY `idx_score_history_changed_by` (`changed_by`,`changed_at`)
) ENGINE=InnoDB AUTO_INCREMENT=144 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='成绩修改历史表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `sensor_reading`
--

DROP TABLE IF EXISTS `sensor_reading`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sensor_reading` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '读数ID',
  `device_id` bigint(20) NOT NULL COMMENT '设备ID',
  `room_id` bigint(20) NOT NULL COMMENT '房间ID',
  `metric` varchar(64) NOT NULL COMMENT '指标',
  `value` decimal(12,3) NOT NULL COMMENT '指标值',
  `unit` varchar(32) NOT NULL COMMENT '单位',
  `collected_at` datetime NOT NULL COMMENT '采集时间',
  `alarm_flag` tinyint(4) NOT NULL DEFAULT '0' COMMENT '是否异常',
  PRIMARY KEY (`id`),
  KEY `idx_reading_room_metric_time` (`room_id`,`metric`,`collected_at`),
  KEY `idx_reading_device_time` (`device_id`,`collected_at`)
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='传感器读数表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `server_node`
--

DROP TABLE IF EXISTS `server_node`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `server_node` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '服务器节点ID',
  `host_name` varchar(128) NOT NULL COMMENT '主机名',
  `ip` varchar(64) NOT NULL COMMENT 'IP地址',
  `role` varchar(64) NOT NULL COMMENT '节点角色',
  `status` varchar(32) NOT NULL DEFAULT 'normal' COMMENT '状态',
  `last_check_at` datetime DEFAULT NULL COMMENT '最近检查时间',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `created_by` bigint(20) DEFAULT NULL COMMENT '创建人',
  `updated_by` bigint(20) DEFAULT NULL COMMENT '更新人',
  `deleted` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除',
  PRIMARY KEY (`id`),
  KEY `idx_server_node_role` (`role`,`status`)
) ENGINE=InnoDB AUTO_INCREMENT=3 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='服务器节点表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `stock_flow`
--

DROP TABLE IF EXISTS `stock_flow`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `stock_flow` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '库存流水ID',
  `material_id` bigint(20) NOT NULL COMMENT '物品ID',
  `batch_id` bigint(20) DEFAULT NULL COMMENT '批次ID',
  `flow_type` varchar(32) NOT NULL COMMENT '流水类型',
  `quantity` decimal(12,2) NOT NULL COMMENT '变动数量',
  `related_id` bigint(20) DEFAULT NULL COMMENT '关联业务ID',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `created_by` bigint(20) DEFAULT NULL COMMENT '操作人',
  PRIMARY KEY (`id`),
  KEY `idx_stock_flow_material` (`material_id`,`created_at`),
  KEY `idx_stock_flow_batch` (`batch_id`)
) ENGINE=InnoDB AUTO_INCREMENT=15 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='库存流水表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `student_class`
--

DROP TABLE IF EXISTS `student_class`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `student_class` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '学生班级关系ID',
  `class_id` bigint(20) NOT NULL COMMENT '教学班级ID',
  `student_id` bigint(20) NOT NULL COMMENT '学生用户ID',
  `joined_at` datetime DEFAULT NULL COMMENT '加入时间',
  `left_at` datetime DEFAULT NULL COMMENT '离开时间',
  `status` varchar(32) NOT NULL DEFAULT 'active' COMMENT '成员状态',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `created_by` bigint(20) DEFAULT NULL COMMENT '创建人',
  `updated_by` bigint(20) DEFAULT NULL COMMENT '更新人',
  `deleted` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除',
  PRIMARY KEY (`id`),
  KEY `idx_student_class_class` (`class_id`,`status`,`deleted`),
  KEY `idx_student_class_student` (`student_id`,`status`,`deleted`)
) ENGINE=InnoDB AUTO_INCREMENT=2749 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='学生班级关系表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `submission_history`
--

DROP TABLE IF EXISTS `submission_history`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `submission_history` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '提交版本历史ID',
  `submission_id` bigint(20) NOT NULL COMMENT '实验提交ID',
  `version_no` int(11) NOT NULL COMMENT '版本号',
  `content` text COMMENT '该版本报告内容',
  `status` varchar(32) NOT NULL COMMENT '该版本提交状态',
  `submitted_at` datetime NOT NULL COMMENT '该版本提交时间',
  `is_late` tinyint(4) NOT NULL DEFAULT '0' COMMENT '该版本是否迟交',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `created_by` bigint(20) DEFAULT NULL COMMENT '创建人',
  `updated_by` bigint(20) DEFAULT NULL COMMENT '更新人',
  `deleted` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_submission_history_version` (`submission_id`,`version_no`),
  KEY `idx_submission_history_time` (`submission_id`,`submitted_at`,`deleted`)
) ENGINE=InnoDB AUTO_INCREMENT=517 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='实验报告提交版本历史表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `submission_review_item`
--

DROP TABLE IF EXISTS `submission_review_item`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `submission_review_item` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '分项评分ID',
  `review_id` bigint(20) NOT NULL COMMENT '批阅记录ID',
  `item_name` varchar(128) NOT NULL COMMENT '评分项',
  `max_score` decimal(5,2) NOT NULL COMMENT '评分项满分',
  `score` decimal(5,2) NOT NULL COMMENT '评分项得分',
  `comment` varchar(500) DEFAULT NULL COMMENT '分项评价',
  `sort_order` int(11) NOT NULL DEFAULT '0' COMMENT '排序',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `created_by` bigint(20) DEFAULT NULL COMMENT '创建人',
  `updated_by` bigint(20) DEFAULT NULL COMMENT '更新人',
  `deleted` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除',
  PRIMARY KEY (`id`),
  KEY `idx_review_item_review` (`review_id`,`sort_order`,`deleted`)
) ENGINE=InnoDB AUTO_INCREMENT=288 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='实验报告分项评分表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `sys_permission`
--

DROP TABLE IF EXISTS `sys_permission`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_permission` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '权限ID',
  `permission_code` varchar(128) NOT NULL COMMENT '权限编码',
  `permission_name` varchar(128) NOT NULL COMMENT '权限名称',
  `resource` varchar(128) NOT NULL COMMENT '资源路径或菜单编码',
  `action` varchar(32) NOT NULL COMMENT '动作',
  `permission_type` varchar(32) NOT NULL COMMENT '权限类型',
  `parent_id` bigint(20) DEFAULT NULL COMMENT '父级权限',
  `sort_order` int(11) NOT NULL DEFAULT '0' COMMENT '排序',
  `status` varchar(32) NOT NULL DEFAULT 'enabled' COMMENT '状态',
  `is_system` tinyint(4) NOT NULL DEFAULT '0',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `created_by` bigint(20) DEFAULT NULL COMMENT '创建人',
  `updated_by` bigint(20) DEFAULT NULL COMMENT '更新人',
  `deleted` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_sys_permission_code` (`permission_code`),
  KEY `idx_sys_permission_parent` (`parent_id`),
  KEY `idx_sys_permission_type` (`permission_type`)
) ENGINE=InnoDB AUTO_INCREMENT=4050 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='权限表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `sys_role`
--

DROP TABLE IF EXISTS `sys_role`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_role` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '角色ID',
  `role_code` varchar(64) NOT NULL COMMENT '角色编码',
  `role_name` varchar(64) NOT NULL COMMENT '角色名称',
  `description` varchar(255) DEFAULT NULL COMMENT '描述',
  `status` varchar(32) NOT NULL DEFAULT 'enabled' COMMENT '状态',
  `sort_order` int(11) NOT NULL DEFAULT '0',
  `is_system` tinyint(4) NOT NULL DEFAULT '0',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `created_by` bigint(20) DEFAULT NULL COMMENT '创建人',
  `updated_by` bigint(20) DEFAULT NULL COMMENT '更新人',
  `deleted` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_sys_role_code` (`role_code`)
) ENGINE=InnoDB AUTO_INCREMENT=9 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='角色表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `sys_role_permission`
--

DROP TABLE IF EXISTS `sys_role_permission`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_role_permission` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT 'ID',
  `role_id` bigint(20) NOT NULL COMMENT '角色ID',
  `permission_id` bigint(20) NOT NULL COMMENT '权限ID',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `created_by` bigint(20) DEFAULT NULL,
  `created_time` datetime DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_role_permission` (`role_id`,`permission_id`),
  KEY `idx_role_permission_permission` (`permission_id`)
) ENGINE=InnoDB AUTO_INCREMENT=1702 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='角色权限关联表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `sys_user`
--

DROP TABLE IF EXISTS `sys_user`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_user` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '用户ID',
  `username` varchar(64) NOT NULL COMMENT '登录账号',
  `password` varchar(255) NOT NULL COMMENT '加密密码',
  `real_name` varchar(64) NOT NULL COMMENT '姓名',
  `phone` varchar(32) DEFAULT NULL COMMENT '手机号',
  `email` varchar(128) DEFAULT NULL COMMENT '邮箱',
  `dept` varchar(128) DEFAULT NULL COMMENT '所属部门',
  `user_type` varchar(32) NOT NULL COMMENT '用户类型',
  `status` varchar(32) NOT NULL DEFAULT 'enabled' COMMENT '状态',
  `last_login_at` datetime DEFAULT NULL COMMENT '最近登录时间',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `created_by` bigint(20) DEFAULT NULL COMMENT '创建人',
  `updated_by` bigint(20) DEFAULT NULL COMMENT '更新人',
  `deleted` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_sys_user_username` (`username`),
  KEY `idx_sys_user_type_status` (`user_type`,`status`)
) ENGINE=InnoDB AUTO_INCREMENT=2076894730263729798 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='用户表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `sys_user_role`
--

DROP TABLE IF EXISTS `sys_user_role`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_user_role` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT 'ID',
  `user_id` bigint(20) NOT NULL COMMENT '用户ID',
  `role_id` bigint(20) NOT NULL COMMENT '角色ID',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `created_by` bigint(20) DEFAULT NULL,
  `created_time` datetime DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_role` (`user_id`,`role_id`),
  KEY `idx_user_role_role` (`role_id`)
) ENGINE=InnoDB AUTO_INCREMENT=34 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='用户角色关联表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `system_alert_event`
--

DROP TABLE IF EXISTS `system_alert_event`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `system_alert_event` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `alert_no` varchar(64) NOT NULL,
  `rule_id` bigint(20) NOT NULL,
  `rule_code` varchar(64) NOT NULL,
  `rule_name` varchar(128) NOT NULL,
  `node_key` varchar(128) NOT NULL,
  `metric_code` varchar(128) NOT NULL,
  `dimension_type` varchar(32) NOT NULL,
  `dimension_key` varchar(255) NOT NULL,
  `severity` varchar(16) NOT NULL,
  `status` varchar(32) NOT NULL,
  `trigger_value` decimal(20,4) DEFAULT NULL,
  `latest_value` decimal(20,4) DEFAULT NULL,
  `threshold_value` decimal(20,4) NOT NULL,
  `trigger_count` int(11) NOT NULL DEFAULT '1',
  `alert_fingerprint` char(64) NOT NULL,
  `open_fingerprint` char(64) DEFAULT NULL,
  `first_triggered_at` datetime(3) NOT NULL,
  `last_triggered_at` datetime(3) NOT NULL,
  `acknowledged_at` datetime(3) DEFAULT NULL,
  `acknowledged_by` bigint(20) DEFAULT NULL,
  `acknowledge_remark` varchar(500) DEFAULT NULL,
  `recovered_at` datetime(3) DEFAULT NULL,
  `recovery_value` decimal(20,4) DEFAULT NULL,
  `recovery_reason` varchar(32) DEFAULT NULL,
  `recovery_remark` varchar(500) DEFAULT NULL,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_monitor_alert_no` (`alert_no`),
  UNIQUE KEY `uk_monitor_alert_open_fingerprint` (`open_fingerprint`),
  KEY `idx_monitor_alert_status_time` (`status`,`first_triggered_at`),
  KEY `idx_monitor_alert_rule` (`rule_id`,`first_triggered_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='运维监控告警事件';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `system_log`
--

DROP TABLE IF EXISTS `system_log`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `system_log` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `level` varchar(16) NOT NULL,
  `service_name` varchar(128) NOT NULL,
  `message` varchar(500) NOT NULL,
  `logged_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_system_log_time` (`logged_at`),
  KEY `idx_system_log_level` (`level`)
) ENGINE=InnoDB AUTO_INCREMENT=2 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='系统运行日志';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `system_monitor_rule`
--

DROP TABLE IF EXISTS `system_monitor_rule`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `system_monitor_rule` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `rule_code` varchar(64) NOT NULL,
  `rule_name` varchar(128) NOT NULL,
  `metric_code` varchar(128) NOT NULL,
  `node_key` varchar(128) NOT NULL,
  `dimension_type` varchar(32) NOT NULL,
  `dimension_key` varchar(255) NOT NULL,
  `rule_operator` varchar(16) NOT NULL,
  `threshold_value` decimal(20,4) NOT NULL,
  `severity` varchar(16) NOT NULL,
  `consecutive_trigger_count` int(11) NOT NULL DEFAULT '1',
  `consecutive_recover_count` int(11) NOT NULL DEFAULT '1',
  `evaluation_interval_seconds` int(11) NOT NULL DEFAULT '60',
  `enabled` tinyint(4) NOT NULL DEFAULT '0',
  `current_trigger_count` int(11) NOT NULL DEFAULT '0',
  `current_recover_count` int(11) NOT NULL DEFAULT '0',
  `last_metric_value` decimal(20,4) DEFAULT NULL,
  `last_evaluated_at` datetime(3) DEFAULT NULL,
  `version` int(11) NOT NULL DEFAULT '0',
  `created_by` bigint(20) DEFAULT NULL,
  `updated_by` bigint(20) DEFAULT NULL,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `deleted` tinyint(4) NOT NULL DEFAULT '0',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_monitor_rule_code` (`rule_code`),
  KEY `idx_monitor_rule_enabled_metric` (`enabled`,`deleted`,`metric_code`)
) ENGINE=InnoDB AUTO_INCREMENT=4 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='运维监控告警规则';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `system_monitor_snapshot`
--

DROP TABLE IF EXISTS `system_monitor_snapshot`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `system_monitor_snapshot` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `snapshot_batch_no` varchar(64) NOT NULL,
  `node_key` varchar(128) NOT NULL,
  `category` varchar(32) NOT NULL,
  `metric_code` varchar(128) NOT NULL,
  `metric_value` decimal(20,4) DEFAULT NULL,
  `metric_text` varchar(500) DEFAULT NULL,
  `unit` varchar(32) DEFAULT NULL,
  `dimension_type` varchar(32) NOT NULL DEFAULT 'application',
  `dimension_key` varchar(255) NOT NULL DEFAULT 'current',
  `healthy` tinyint(4) DEFAULT NULL,
  `collected_at` datetime(3) NOT NULL,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_monitor_snapshot_batch_metric_dimension` (`snapshot_batch_no`,`metric_code`,`dimension_type`,`dimension_key`),
  KEY `idx_monitor_snapshot_trend` (`node_key`,`metric_code`,`dimension_type`,`dimension_key`,`collected_at`),
  KEY `idx_monitor_snapshot_category_time` (`category`,`collected_at`),
  KEY `idx_monitor_snapshot_time` (`collected_at`)
) ENGINE=InnoDB AUTO_INCREMENT=60000 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='运维监控分钟快照';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `teaching_class`
--

DROP TABLE IF EXISTS `teaching_class`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `teaching_class` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '教学班级ID',
  `class_code` varchar(64) NOT NULL COMMENT '班级编码',
  `class_name` varchar(128) NOT NULL COMMENT '班级名称',
  `grade` varchar(32) DEFAULT NULL COMMENT '年级',
  `major` varchar(128) DEFAULT NULL COMMENT '专业',
  `status` varchar(32) NOT NULL DEFAULT 'enabled' COMMENT '状态',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `created_by` bigint(20) DEFAULT NULL COMMENT '创建人',
  `updated_by` bigint(20) DEFAULT NULL COMMENT '更新人',
  `deleted` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_teaching_class_code` (`class_code`),
  KEY `idx_teaching_class_grade_major_status` (`grade`,`major`,`status`,`deleted`)
) ENGINE=InnoDB AUTO_INCREMENT=2576 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='教学班级表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `threshold_rule`
--

DROP TABLE IF EXISTS `threshold_rule`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `threshold_rule` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '阈值规则ID',
  `room_id` bigint(20) DEFAULT NULL COMMENT '房间ID',
  `metric` varchar(64) NOT NULL COMMENT '指标',
  `min_value` decimal(12,3) DEFAULT NULL COMMENT '最小值',
  `max_value` decimal(12,3) DEFAULT NULL COMMENT '最大值',
  `level` varchar(32) NOT NULL COMMENT '告警等级',
  `continuous_count` int(11) NOT NULL DEFAULT '1' COMMENT '连续触发次数',
  `enabled` tinyint(4) NOT NULL DEFAULT '1' COMMENT '是否启用',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `created_by` bigint(20) DEFAULT NULL COMMENT '创建人',
  `updated_by` bigint(20) DEFAULT NULL COMMENT '更新人',
  `deleted` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除',
  PRIMARY KEY (`id`),
  KEY `idx_threshold_metric_room` (`metric`,`room_id`,`enabled`)
) ENGINE=InnoDB AUTO_INCREMENT=4 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='阈值规则表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `user_qualification`
--

DROP TABLE IF EXISTS `user_qualification`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `user_qualification` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '资质ID',
  `user_id` bigint(20) NOT NULL COMMENT '用户ID',
  `qualification_type` varchar(64) NOT NULL COMMENT '资质类型',
  `certificate_no` varchar(128) DEFAULT NULL COMMENT '证书编号',
  `valid_from` date DEFAULT NULL COMMENT '有效开始日期',
  `valid_to` date DEFAULT NULL COMMENT '有效结束日期',
  `status` varchar(32) NOT NULL DEFAULT 'valid' COMMENT '状态',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `created_by` bigint(20) DEFAULT NULL COMMENT '创建人',
  `updated_by` bigint(20) DEFAULT NULL COMMENT '更新人',
  `deleted` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除',
  PRIMARY KEY (`id`),
  KEY `idx_qualification_user` (`user_id`,`qualification_type`,`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='用户实验资质表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `vision_event`
--

DROP TABLE IF EXISTS `vision_event`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `vision_event` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `source` varchar(128) NOT NULL,
  `event_type` varchar(32) NOT NULL,
  `result` text,
  `confidence` decimal(5,2) DEFAULT NULL,
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_vision_event_type_time` (`event_type`,`create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `visit_log`
--

DROP TABLE IF EXISTS `visit_log`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `visit_log` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT 'visit log id',
  `scene_no` varchar(64) NOT NULL COMMENT 'scene number',
  `visitor_type` varchar(64) NOT NULL COMMENT 'visitor type',
  `source` varchar(128) DEFAULT NULL COMMENT 'visit source',
  `visited_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `created_by` bigint(20) DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_visit_log_scene` (`scene_no`,`visited_at`)
) ENGINE=InnoDB AUTO_INCREMENT=2 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='panorama visit logs';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping events for database 'lab_management'
--

--
-- Dumping routines for database 'lab_management'
--
/*!40103 SET TIME_ZONE=@OLD_TIME_ZONE */;

/*!40101 SET SQL_MODE=@OLD_SQL_MODE */;
/*!40014 SET FOREIGN_KEY_CHECKS=@OLD_FOREIGN_KEY_CHECKS */;
/*!40014 SET UNIQUE_CHECKS=@OLD_UNIQUE_CHECKS */;
/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
/*!40111 SET SQL_NOTES=@OLD_SQL_NOTES */;

-- Dump completed on 2026-07-15 11:24:05

-- ============================================================
-- MES 生产工单与报工系统 初始化脚本（MySQL 8.0）
-- ============================================================
SET NAMES utf8mb4;

CREATE DATABASE IF NOT EXISTS mes DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE mes;

CREATE TABLE IF NOT EXISTS mes_product (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  code VARCHAR(32) NOT NULL,
  name VARCHAR(64) NOT NULL,
  spec VARCHAR(128) DEFAULT NULL,
  unit VARCHAR(16) DEFAULT '件',
  status TINYINT NOT NULL DEFAULT 1,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  UNIQUE KEY uk_product_code (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS mes_work_order (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  order_no VARCHAR(64) NOT NULL,
  product_id BIGINT NOT NULL,
  plan_qty INT NOT NULL,
  completed_qty INT NOT NULL DEFAULT 0,
  status TINYINT NOT NULL DEFAULT 0 COMMENT '0待下达 1已下达 2生产中 3已完工 4已关闭',
  priority TINYINT NOT NULL DEFAULT 2 COMMENT '1高 2中 3低',
  plan_start_date DATE DEFAULT NULL,
  plan_end_date DATE DEFAULT NULL,
  created_by VARCHAR(64) DEFAULT 'system',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  version INT NOT NULL DEFAULT 0,
  UNIQUE KEY uk_work_order_no (order_no),
  KEY idx_work_order_product (product_id),
  KEY idx_work_order_status_time (status, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS mes_work_order_process (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  work_order_id BIGINT NOT NULL,
  seq_no INT NOT NULL,
  process_name VARCHAR(64) NOT NULL,
  workstation VARCHAR(64) DEFAULT NULL,
  plan_qty INT NOT NULL,
  completed_qty INT NOT NULL DEFAULT 0,
  status TINYINT NOT NULL DEFAULT 0 COMMENT '0待生产 1生产中 2已完工',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  UNIQUE KEY uk_process_order_seq (work_order_id, seq_no),
  KEY idx_process_order (work_order_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS mes_report (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  report_no VARCHAR(64) NOT NULL,
  work_order_id BIGINT NOT NULL,
  process_id BIGINT NOT NULL,
  operator VARCHAR(64) DEFAULT 'system',
  equipment_id BIGINT DEFAULT NULL,
  total_qty INT NOT NULL,
  good_qty INT NOT NULL DEFAULT 0,
  defect_qty INT NOT NULL DEFAULT 0,
  work_hours DECIMAL(8,2) DEFAULT NULL,
  report_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  remark VARCHAR(255) DEFAULT NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  UNIQUE KEY uk_report_no (report_no),
  KEY idx_report_process_time (process_id, report_time),
  KEY idx_report_order (work_order_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS mes_equipment (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  code VARCHAR(32) NOT NULL,
  name VARCHAR(64) NOT NULL,
  workshop VARCHAR(64) DEFAULT NULL,
  status TINYINT NOT NULL DEFAULT 1 COMMENT '0停机 1运行 2检修',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  UNIQUE KEY uk_equipment_code (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS mes_operation_log (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  operator VARCHAR(64) DEFAULT NULL,
  action VARCHAR(128) DEFAULT NULL,
  method VARCHAR(255) DEFAULT NULL,
  cost_ms BIGINT DEFAULT 0,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  KEY idx_oplog_created (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 演示数据
INSERT IGNORE INTO mes_product (id, code, name, spec, unit) VALUES
  (1, 'P001', '减速机壳体', 'HT250 铸件', '件'),
  (2, 'P002', '控制柜总成', '800*600*200', '套');

INSERT IGNORE INTO mes_equipment (id, code, name, workshop, status) VALUES
  (1, 'EQ001', '数控车床', '一车间', 1),
  (2, 'EQ002', '加工中心', '一车间', 1),
  (3, 'EQ003', '装配工位', '二车间', 1);

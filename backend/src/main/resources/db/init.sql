-- next12306 数据库初始化脚本
-- 分库分表示例：db_seat_1（余票查询库，按车次分库）

CREATE DATABASE IF NOT EXISTS db_seat_1 DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

USE db_seat_1;

-- 列车座位表
CREATE TABLE IF NOT EXISTS train_seat (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    train_no VARCHAR(20) NOT NULL COMMENT '车次号',
    carriage_no INT NOT NULL COMMENT '车厢号',
    seat_no VARCHAR(10) NOT NULL COMMENT '座位号',
    seat_type VARCHAR(10) NOT NULL COMMENT '座位类型：商务座/一等座/二等座/无座',
    status TINYINT NOT NULL DEFAULT 0 COMMENT '状态：0=空闲 1=已售 2=锁定',
    start_station VARCHAR(50) NOT NULL COMMENT '起始站',
    end_station VARCHAR(50) NOT NULL COMMENT '终点站',
    sale_date DATE NOT NULL COMMENT '售卖日期',
    price DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '票价',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_train_date (train_no, sale_date),
    INDEX idx_train_carriage (train_no, carriage_no)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='列车座位表';

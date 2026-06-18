-- ============================================================
-- next12306 数据库完整建表脚本（DDL = Data Definition Language）
-- 来源：参考项目 sql/ 目录
-- 使用：mysql -u root -p < schema.sql
-- ============================================================

-- ==================== 1. 主业务库 test1 ====================
CREATE DATABASE IF NOT EXISTS test1 DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_bin;

USE test1;

DROP TABLE IF EXISTS `train_province`;
CREATE TABLE `train_province` (
  `id` int(11) NOT NULL AUTO_INCREMENT,
  `name` varchar(20) COLLATE utf8mb4_bin NOT NULL DEFAULT '' COMMENT '省/直辖市名称',
  `short_name` varchar(10) COLLATE utf8mb4_bin NOT NULL DEFAULT '' COMMENT '省份简称',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_bin;

DROP TABLE IF EXISTS `train_city`;
CREATE TABLE `train_city` (
  `id` int(11) NOT NULL AUTO_INCREMENT,
  `name` varchar(20) COLLATE utf8mb4_bin NOT NULL DEFAULT '' COMMENT '城市名称',
  `province_id` int(11) NOT NULL DEFAULT '0' COMMENT '所属省份',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_bin;

DROP TABLE IF EXISTS `train_station`;
CREATE TABLE `train_station` (
  `id` int(11) NOT NULL AUTO_INCREMENT,
  `name` varchar(20) COLLATE utf8mb4_bin NOT NULL DEFAULT '' COMMENT '站点名称',
  `city_id` int(11) NOT NULL DEFAULT '0' COMMENT '城市id',
  PRIMARY KEY (`id`),
  KEY `idx_name` (`name`) USING BTREE,
  KEY `idx_cityid` (`city_id`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_bin;

DROP TABLE IF EXISTS `train_number`;
CREATE TABLE `train_number` (
  `id` int(11) NOT NULL AUTO_INCREMENT,
  `name` varchar(20) COLLATE utf8mb4_bin NOT NULL DEFAULT '' COMMENT '车次',
  `from_station_id` int(11) NOT NULL DEFAULT '0' COMMENT '始发站',
  `from_city_id` int(11) NOT NULL DEFAULT '0' COMMENT '始发城市',
  `to_station_id` int(11) NOT NULL DEFAULT '0' COMMENT '终点站',
  `to_city_id` int(11) NOT NULL DEFAULT '0' COMMENT '终点城市',
  `train_type` varchar(10) COLLATE utf8mb4_bin NOT NULL COMMENT '车型，CRH2/CRH5',
  `type` smallint(6) NOT NULL DEFAULT '0' COMMENT '1高铁 2动车 3特快 4普快',
  `seat_num` int(11) NOT NULL DEFAULT '0' COMMENT '座位总数',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uniq_name` (`name`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_bin;

DROP TABLE IF EXISTS `train_number_detail`;
CREATE TABLE `train_number_detail` (
  `id` int(20) NOT NULL AUTO_INCREMENT,
  `train_number_id` int(11) NOT NULL DEFAULT '0' COMMENT '车次ID',
  `from_station_id` int(11) NOT NULL DEFAULT '0' COMMENT '出发站',
  `from_city_id` int(11) NOT NULL DEFAULT '0' COMMENT '出发城市',
  `to_station_id` int(11) NOT NULL COMMENT '到达站',
  `to_city_id` int(11) NOT NULL DEFAULT '0' COMMENT '到达城市',
  `station_index` int(11) NOT NULL DEFAULT '0' COMMENT '站序',
  `relative_minute` int(11) NOT NULL DEFAULT '0' COMMENT '相对出发分钟数',
  `wait_minute` int(11) NOT NULL DEFAULT '0' COMMENT '到站等待分钟',
  `money` varchar(50) COLLATE utf8mb4_bin NOT NULL DEFAULT '' COMMENT '价格',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uniq_numberid_index` (`train_number_id`,`station_index`) USING BTREE,
  UNIQUE KEY `uniq_numberid_from` (`train_number_id`,`from_station_id`) USING BTREE,
  UNIQUE KEY `uniq_numberid_to` (`train_number_id`,`to_station_id`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_bin;

DROP TABLE IF EXISTS `train_user`;
CREATE TABLE `train_user` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `name` varchar(100) COLLATE utf8mb4_bin NOT NULL DEFAULT '' COMMENT '姓名',
  `password` varchar(100) COLLATE utf8mb4_bin NOT NULL DEFAULT '' COMMENT '密码',
  `telephone` varchar(20) COLLATE utf8mb4_bin NOT NULL DEFAULT '' COMMENT '手机号',
  `mail` varchar(50) COLLATE utf8mb4_bin NOT NULL DEFAULT '' COMMENT '邮箱',
  `status` int(11) NOT NULL DEFAULT '0' COMMENT '0申请中 1通过 2禁用',
  PRIMARY KEY (`id`),
  UNIQUE KEY `idx_name` (`name`) USING BTREE,
  UNIQUE KEY `idx_telephone` (`telephone`) USING BTREE,
  UNIQUE KEY `idx_mail` (`mail`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_bin;

DROP TABLE IF EXISTS `train_traveller`;
CREATE TABLE `train_traveller` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `name` varchar(20) COLLATE utf8mb4_bin NOT NULL DEFAULT '' COMMENT '姓名',
  `adult_flag` tinyint(4) NOT NULL DEFAULT '0' COMMENT '0成人 1儿童',
  `sex` tinyint(4) NOT NULL DEFAULT '0' COMMENT '0未知 1男 2女',
  `id_type` smallint(6) NOT NULL COMMENT '0未知 1身份证 2护照',
  `id_number` varchar(50) COLLATE utf8mb4_bin NOT NULL DEFAULT '' COMMENT '证件号码',
  `contact` varchar(20) COLLATE utf8mb4_bin NOT NULL DEFAULT '' COMMENT '联系方式',
  `address` varchar(100) COLLATE utf8mb4_bin NOT NULL DEFAULT '' COMMENT '地址',
  `email` varchar(50) COLLATE utf8mb4_bin NOT NULL COMMENT '邮箱',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_bin;

DROP TABLE IF EXISTS `train_user_traveller`;
CREATE TABLE `train_user_traveller` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `user_id` bigint(20) NOT NULL DEFAULT '0',
  `traveller_id` bigint(20) NOT NULL DEFAULT '0',
  PRIMARY KEY (`id`),
  KEY `idx_userid` (`user_id`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_bin;

DROP TABLE IF EXISTS `sys_user`;
CREATE TABLE `sys_user` (
  `id` int(11) NOT NULL AUTO_INCREMENT,
  `username` varchar(20) NOT NULL DEFAULT '' COMMENT '用户名',
  `telephone` varchar(13) NOT NULL DEFAULT '' COMMENT '手机号',
  `mail` varchar(20) NOT NULL DEFAULT '' COMMENT '邮箱',
  `password` varchar(40) NOT NULL DEFAULT '' COMMENT '密码',
  `dept_id` int(11) NOT NULL DEFAULT '0' COMMENT '部门id',
  `status` int(11) NOT NULL DEFAULT '1' COMMENT '1正常 0冻结 2删除',
  `remark` varchar(200) DEFAULT '' COMMENT '备注',
  `operator` varchar(20) NOT NULL DEFAULT '' COMMENT '操作者',
  `operate_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `operate_ip` varchar(20) NOT NULL DEFAULT '',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_bin;

-- ==================== 2. 订单库 t_train_order ====================
CREATE DATABASE IF NOT EXISTS t_train_order DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_bin;

USE t_train_order;

DROP TABLE IF EXISTS `train_order`;
CREATE TABLE `train_order` (
  `id` bigint(21) NOT NULL AUTO_INCREMENT,
  `order_id` varchar(40) COLLATE utf8mb4_bin NOT NULL COMMENT '订单号',
  `ticket` varchar(60) COLLATE utf8mb4_bin NOT NULL COMMENT '日期',
  `user_id` bigint(20) NOT NULL DEFAULT '0' COMMENT '用户ID',
  `train_number_id` int(11) NOT NULL DEFAULT '0' COMMENT '车次ID',
  `from_station_id` int(11) NOT NULL DEFAULT '0' COMMENT '出发站',
  `to_station_id` int(11) NOT NULL DEFAULT '0' COMMENT '到达站',
  `train_start` datetime NOT NULL COMMENT '发车时间',
  `train_end` datetime NOT NULL COMMENT '到达时间',
  `total_money` int(11) NOT NULL DEFAULT '0' COMMENT '总金额',
  `status` int(11) NOT NULL DEFAULT '0' COMMENT '10待支付 20已支付 30超时取消 40已退款',
  `refund_status` int(11) NOT NULL DEFAULT '0' COMMENT '10提交 20审核 30退款中 40成功 50失败',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `expire_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '最晚支付时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uniq_orderid` (`order_id`) USING BTREE,
  KEY `idx_trainnumberid_ticket` (`train_number_id`,`ticket`) USING BTREE,
  KEY `idx_userid` (`user_id`) USING BTREE,
  KEY `idx_expiretime` (`expire_time`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_bin;

DROP TABLE IF EXISTS `train_order_detail`;
CREATE TABLE `train_order_detail` (
  `id` bigint(21) NOT NULL AUTO_INCREMENT,
  `order_id` varchar(40) COLLATE utf8mb4_bin NOT NULL COMMENT '订单号',
  `parent_order_id` varchar(40) COLLATE utf8mb4_bin NOT NULL COMMENT '主订单号',
  `ticket` varchar(60) COLLATE utf8mb4_bin NOT NULL COMMENT '日期',
  `user_id` bigint(20) NOT NULL DEFAULT '0',
  `traveller_id` bigint(20) NOT NULL DEFAULT '0' COMMENT '乘客ID',
  `train_number_id` int(11) NOT NULL DEFAULT '0',
  `from_station_id` int(11) NOT NULL DEFAULT '0',
  `to_station_id` int(11) NOT NULL DEFAULT '0',
  `carriage_number` int(11) NOT NULL COMMENT '车厢号',
  `row_number` int(11) NOT NULL DEFAULT '0' COMMENT '排号',
  `seat_number` int(11) NOT NULL DEFAULT '0' COMMENT '座位号',
  `seat_level` int(11) NOT NULL DEFAULT '2' COMMENT '0特等 1一等 2二等 3无座',
  `train_start` datetime NOT NULL,
  `train_end` datetime NOT NULL,
  `money` int(11) NOT NULL DEFAULT '0' COMMENT '票价',
  `show_number` varchar(20) COLLATE utf8mb4_bin NOT NULL DEFAULT '',
  `status` int(11) NOT NULL DEFAULT '0' COMMENT '10待支付 20已支付 30超时取消',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `expire_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uniq_orderid` (`order_id`) USING BTREE,
  KEY `idx_parentorderid` (`parent_order_id`) USING BTREE,
  KEY `idx_userid` (`user_id`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_bin;

-- ==================== 3. 座位分库 db_seat_1 ~ db_seat_5 ====================
-- 每个分库结构相同，需要逐个创建

CREATE DATABASE IF NOT EXISTS db_seat_1 DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_bin;
CREATE DATABASE IF NOT EXISTS db_seat_2 DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_bin;
CREATE DATABASE IF NOT EXISTS db_seat_3 DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_bin;
CREATE DATABASE IF NOT EXISTS db_seat_4 DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_bin;
CREATE DATABASE IF NOT EXISTS db_seat_5 DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_bin;

-- 座位表 DDL（5 个分库结构相同，逐个执行）

USE db_seat_1;
DROP TABLE IF EXISTS `train_seat`;
CREATE TABLE `train_seat` (
  `id` bigint(21) NOT NULL AUTO_INCREMENT,
  `ticket` varchar(60) COLLATE utf8mb4_bin NOT NULL COMMENT '日期 yyyy-MM-dd',
  `user_id` bigint(20) NOT NULL DEFAULT '0' COMMENT '用户ID',
  `traveller_id` bigint(20) NOT NULL DEFAULT '0' COMMENT '乘客ID',
  `train_number_id` int(11) NOT NULL DEFAULT '0' COMMENT '车次ID',
  `carriage_number` int(11) NOT NULL COMMENT '车厢号',
  `row_number` int(11) NOT NULL DEFAULT '0' COMMENT '排号',
  `seat_number` int(11) NOT NULL DEFAULT '0' COMMENT '座位号',
  `seat_level` int(11) NOT NULL DEFAULT '2' COMMENT '0特等 1一等 2二等 3无座',
  `train_start` datetime NOT NULL COMMENT '发车时间',
  `train_end` datetime NOT NULL COMMENT '到达时间',
  `money` int(11) NOT NULL DEFAULT '0' COMMENT '票价',
  `show_number` varchar(20) COLLATE utf8mb4_bin NOT NULL DEFAULT '',
  `status` int(11) NOT NULL DEFAULT '0' COMMENT '0初始 1已放票 2锁定 3已售 4不外放',
  `from_station_id` int(11) NOT NULL DEFAULT '0',
  `to_station_id` int(11) NOT NULL DEFAULT '0',
  PRIMARY KEY (`id`),
  KEY `idx_trainnumberid_ticket` (`train_number_id`,`ticket`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_bin;

USE db_seat_2; DROP TABLE IF EXISTS `train_seat`; CREATE TABLE `train_seat` LIKE db_seat_1.train_seat;
USE db_seat_3; DROP TABLE IF EXISTS `train_seat`; CREATE TABLE `train_seat` LIKE db_seat_1.train_seat;
USE db_seat_4; DROP TABLE IF EXISTS `train_seat`; CREATE TABLE `train_seat` LIKE db_seat_1.train_seat;
USE db_seat_5; DROP TABLE IF EXISTS `train_seat`; CREATE TABLE `train_seat` LIKE db_seat_1.train_seat;

-- 校园二手书系统建表脚本 库名 campus_book
CREATE DATABASE IF NOT EXISTS campus_book DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
USE campus_book;

DROP TABLE IF EXISTS `user`;
CREATE TABLE `user` (
  `id`           BIGINT       NOT NULL AUTO_INCREMENT COMMENT '用户ID',
  `username`     VARCHAR(32)  NOT NULL COMMENT '用户名(唯一)',
  `password`     VARCHAR(64)  NOT NULL COMMENT '密码(BCrypt加密)',
  `nickname`     VARCHAR(32)  DEFAULT NULL COMMENT '昵称',
  `avatar`       VARCHAR(255) DEFAULT NULL COMMENT '头像URL',
  `phone`        VARCHAR(20)  DEFAULT NULL COMMENT '手机号',
  `credit_score` INT          NOT NULL DEFAULT 100 COMMENT '信用分(默认100)',
  `role`         TINYINT      NOT NULL DEFAULT 0 COMMENT '角色:0普通用户,1管理员',
  `status`       TINYINT      NOT NULL DEFAULT 1 COMMENT '账号状态:1正常,0封禁',
  `deleted`      TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除:0未删除,1已删除',
  `create_time`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_username` (`username`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户表';

DROP TABLE IF EXISTS `book`;
CREATE TABLE `book` (
  `id`             BIGINT        NOT NULL AUTO_INCREMENT COMMENT '图书ID',
  `title`          VARCHAR(100)  NOT NULL COMMENT '书名',
  `description`    VARCHAR(500)  DEFAULT NULL COMMENT '图书描述',
  `price`          DECIMAL(10,2) NOT NULL COMMENT '售价',
  `original_price` DECIMAL(10,2) DEFAULT NULL COMMENT '原价',
  `cover_img`      VARCHAR(255)  DEFAULT NULL COMMENT '封面图片URL',
  `category`       VARCHAR(20)   NOT NULL DEFAULT '其他' COMMENT '分类:教材/考研/小说/其他',
  `seller_id`      BIGINT        NOT NULL COMMENT '卖家ID',
  `status`         TINYINT       NOT NULL DEFAULT 1 COMMENT '状态:0下架,1在售,2已售出',
  `view_count`     INT           NOT NULL DEFAULT 0 COMMENT '浏览量(默认0)',
  `version`        INT           NOT NULL DEFAULT 0 COMMENT '乐观锁版本号(默认0)',
  `deleted`        TINYINT       NOT NULL DEFAULT 0 COMMENT '逻辑删除:0未删除,1已删除',
  `create_time`    DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time`    DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_seller_id` (`seller_id`),
  KEY `idx_status_category` (`status`, `category`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='图书表';

DROP TABLE IF EXISTS `orders`;
CREATE TABLE `orders` (
  `id`          BIGINT        NOT NULL AUTO_INCREMENT COMMENT '订单ID',
  `order_no`    VARCHAR(32)   NOT NULL COMMENT '订单号(唯一)',
  `book_id`     BIGINT        NOT NULL COMMENT '图书ID',
  `buyer_id`    BIGINT        NOT NULL COMMENT '买家ID',
  `seller_id`   BIGINT        NOT NULL COMMENT '卖家ID',
  `amount`      DECIMAL(10,2) NOT NULL COMMENT '订单金额',
  `book_title`     VARCHAR(100)  DEFAULT NULL COMMENT '商品快照:下单时的书名',
  `book_cover_img` VARCHAR(255)  DEFAULT NULL COMMENT '商品快照:下单时的封面',
  `status`      TINYINT       NOT NULL DEFAULT 0 COMMENT '状态:0待付款,1待自提,2已完成,3已取消',
  `pickup_code` VARCHAR(6)    DEFAULT NULL COMMENT '取货码(6位)',
  `remark`      VARCHAR(255)  DEFAULT NULL COMMENT '备注',
  `version`     INT           NOT NULL DEFAULT 0 COMMENT '乐观锁版本号(默认0)',
  `create_time` DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `finish_time` DATETIME      DEFAULT NULL COMMENT '完成时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_order_no` (`order_no`),
  KEY `idx_book_id` (`book_id`),
  KEY `idx_seller_id` (`seller_id`),
  KEY `idx_buyer_status` (`buyer_id`, `status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='订单表';

DROP TABLE IF EXISTS `message`;
CREATE TABLE `message` (
  `id`           BIGINT       NOT NULL AUTO_INCREMENT COMMENT '消息ID',
  `from_user_id` BIGINT       NOT NULL COMMENT '发送者用户ID',
  `to_user_id`   BIGINT       NOT NULL COMMENT '接收者用户ID',
  `book_id`      BIGINT       DEFAULT NULL COMMENT '关联图书ID(可空)',
  `content`      VARCHAR(500) NOT NULL COMMENT '消息内容',
  `is_read`      TINYINT      NOT NULL DEFAULT 0 COMMENT '是否已读:0未读,1已读',
  `create_time`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  KEY `idx_from_user_id` (`from_user_id`),
  KEY `idx_to_user_id` (`to_user_id`),
  KEY `idx_book_id` (`book_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='站内消息表';

-- 内置管理员账号（用户名 admin，密码 admin123，BCrypt 加密，首次部署后请尽快修改）
INSERT INTO `user` (`username`, `password`, `nickname`, `role`, `status`)
VALUES ('admin', '$2a$10$1IdCu8BMjfbj8azGZ/bsmOFuKiVjxAmkEa840Lx1rbmraaG/tCdLq', '管理员', 1, 1);

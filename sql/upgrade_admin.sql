-- 管理端升级脚本：user 表加角色/状态字段 + 内置管理员账号
USE campus_book;

-- 角色:0普通用户,1管理员
ALTER TABLE `user`
  ADD COLUMN `role`   TINYINT NOT NULL DEFAULT 0 COMMENT '角色:0普通用户,1管理员' AFTER `credit_score`;

-- 账号状态:1正常,0封禁(封禁后登录与全部接口即时拒绝)
ALTER TABLE `user`
  ADD COLUMN `status` TINYINT NOT NULL DEFAULT 1 COMMENT '账号状态:1正常,0封禁' AFTER `role`;

-- 内置管理员账号（用户名 admin，密码 admin123，BCrypt 加密，部署后请尽快修改）
INSERT INTO `user` (`username`, `password`, `nickname`, `role`, `status`)
VALUES ('admin', '$2a$10$1IdCu8BMjfbj8azGZ/bsmOFuKiVjxAmkEa840Lx1rbmraaG/tCdLq', '管理员', 1, 1);

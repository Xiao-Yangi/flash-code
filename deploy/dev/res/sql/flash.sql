CREATE TABLE `app` (
    `id`             bigint UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '应用主键ID',
    `user_id`        bigint       NOT NULL COMMENT '所属用户主键ID',
    `app_name`       varchar(10)  DEFAULT NULL COMMENT '应用名称',
    `app_desc`       varchar(255)  DEFAULT NULL COMMENT '应用描述',
    `app_doc`        text         DEFAULT NULL COMMENT '应用需求⽂档',
    `app_type`       tinyint(1) NOT NULL DEFAULT '0' COMMENT '应用类型：0=html，1=vue3，2=vue3_spring',
    `preview_url`    varchar(50)  NOT NULL COMMENT '应用预览地址',
    `app_screenshot` varchar(100) DEFAULT NULL COMMENT '应用封面',
    `deploy_status`  tinyint(1) NOT NULL DEFAULT '0' COMMENT '部署状态：0=未部署，1=已部署',
    `app_url`    varchar(100)  NOT NULL COMMENT '部署成功后应⽤访问网址'
    PRIMARY KEY (`id`),
    KEY `idx_apps_user` (`user_id`)
) ENGINE=InnoDB AUTO_INCREMENT=10000001 DEFAULT CHARSET=utf8mb4 COMMENT='应用信息表'


CREATE TABLE `chat_history` (
    `id`       bigint UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    `app_id`   bigint UNSIGNED NOT NULL COMMENT '应用主键ID',
    `msg_role` INT  NOT NULL COMMENT '消息角色：0=用户，1=AI助手',
    `content`  MEDIUMTEXT NOT NULL COMMENT '消息内容',
    PRIMARY KEY (`id`),
    KEY `idx_chat_history_app` (`app_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='聊天历史记录';
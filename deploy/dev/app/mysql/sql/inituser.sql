-- # 1、初始化数据库：创建nacos外接数据库flashcode_nacos_dev和脚手架业务数据库flashcode_dev
-- # 2、创建用户，用户名：yskdev 密码：ysk@123
-- # 3、授予yskdev用户特定权限

CREATE database if NOT EXISTS `flashcode_nacos_dev` default character set utf8mb4 collate utf8mb4_general_ci;
CREATE database if NOT EXISTS `flashcode_dev` default character set utf8mb4 collate utf8mb4_general_ci;

CREATE USER 'yskdev'@'%' IDENTIFIED BY 'ysk@123';
grant replication slave, replication client on *.* to 'yskdev'@'%';

GRANT ALL PRIVILEGES ON flashcode_nacos_dev.* TO  'yskdev'@'%';
GRANT ALL PRIVILEGES ON flashcode_dev.* TO  'yskdev'@'%';

FLUSH PRIVILEGES;

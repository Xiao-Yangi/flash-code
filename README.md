# xiaoyang-framework-java

> 基于 Spring Boot 3 与 Spring Cloud 的企业级微服务脚手架，开箱即用，快速搭建分布式应用。

## 项目简介

`xiaoyang-framework-java` 是一个基于 Spring Boot 3 + Spring Cloud 构建的企业级微服务框架。项目采用分布式架构设计，整合 Spring Cloud Alibaba 微服务生态，并针对常见业务场景（文件存储、用户管理、系统配置、字典管理、地图服务、消息通知等）提供了高度封装的基础模块。

通过使用本框架，开发者可以快速搭建企业级微服务应用，享受开箱即用的基础设施组件，降低项目初期搭建成本，专注于业务逻辑的实现。

## 技术栈

| 类别 | 技术选型 |
|------|----------|
| 核心框架 | Spring Boot 3.3.3、Spring Cloud 2023.0.3、Spring Cloud Alibaba 2023.0.1.2 |
| JDK | Java 17 |
| ORM 框架 | MyBatis Plus 3.5.7 |
| 数据库 | MySQL 8.0+ |
| 缓存 | Redis + Caffeine（二级缓存架构） |
| 分布式锁 | Redisson 3.29.0 |
| 消息队列 | RabbitMQ |
| 注册中心 / 配置中心 | Nacos 2.x |
| API 网关 | Spring Cloud Gateway |
| 服务调用 | OpenFeign |
| 文件存储 | 阿里云 OSS（对象存储服务） |
| 邮件通知 | Spring Mail（邮箱验证码） |
| 地图服务 | 腾讯地图 API |
| 安全认证 | JWT（JSON Web Token） |
| 工具库 | Hutool 5.8.25 |

## 模块说明

### 1. xiaoyang-admin（管理服务 / B 端）

核心管理服务，提供系统基础管理能力，端口默认 `18083`。

**主要功能模块：**

- **用户模块**：`UserController`
  - 管理员密码登录
  - 用户列表查询（分页）
  - 用户新增 / 编辑
  - 获取当前登录用户信息

- **C 端用户模块**：`AppUserController`（实现 `AppUserFeignClient`，供其他服务远程调用）
  - 按 openId / 邮箱注册与查询
  - 用户编辑、按 ID 查询
  - 用户分页列表查询

- **配置模块**：`SysArgumentController`
  - 系统参数管理（Key-Value 形式）
  - 参数的新增、编辑、列表查询
  - 支持 Feign 远程调用获取配置

- **字典模块**：`SysDictionaryTypeController`
  - 字典类型管理（DictionaryType）
  - 字典数据管理（DictionaryData）
  - 支持无限级别的数据扩展

- **地图模块**：`MapController`（实现 `MapFeignClient`）
  - 省市区区域信息查询（`SysRegion`）
  - 城市拼音首字母分组列表、热门城市
  - 地点搜索建议（POI Search）
  - 根据经纬度定位城市
  - 腾讯地图 API 集成
  - **Redis + Caffeine 二级缓存**：提升区域数据查询性能

### 2. xiaoyang-portal（门户服务 / C 端）

面向 C 端用户的业务服务，提供注册、登录与用户信息管理能力。

**主要接口：** `UserController`

- 微信注册 / 登录（`/user/login/wechat`）
- 发送邮箱验证码（`/user/send_code`）
- 邮箱注册 / 登录（`/user/login/email`）
- 编辑用户信息（`/user/edit`）
- 获取当前登录用户信息（`/user/login_info/get`）
- 退出登录（`/user/logout`）

### 3. xiaoyang-file（文件服务）

专注于文件上传与存储。

- **OSS 模式**：集成阿里云 OSS，实现文件上传、删除等操作
- **预签名 URL**：生成预签名 URL（`SignVO`），支持前端直传文件，减少服务端压力
- **配置管理**：`OSSProperties` 支持从配置中心动态刷新

### 4. xiaoyang-gateway（API 网关）

微服务统一入口，默认端口 `8080`。

- **AuthFilter**：全局认证过滤器，拦截请求并验证 JWT Token
- **路由转发**：将请求路由到对应的微服务
- **白名单机制**：通过 `security.ignore.whites` 配置无需认证的 URL 路径
- **异常处理**：`GatewayExceptionHandler` 统一处理网关层异常

### 5. xiaoyang-common（公共组件）

封装所有服务共用的基础能力和工具类。

| 子模块 | 功能描述 |
|--------|----------|
| xiaoyang-common-core | 核心工具包：JSON 转换、线程池配置、AES 加解密、分页工具等 |
| xiaoyang-common-domain | 通用领域对象：统一响应 `R<T>`、分页对象、Token VO、响应码枚举等 |
| xiaoyang-common-security | 安全模块：JWT Token 生成 / 解析 / 验证，全局异常处理 |
| xiaoyang-common-redis | Redis 操作封装：丰富的数据结构操作及分布式锁（`RedissonLockService`） |
| xiaoyang-common-cache | 二级缓存配置：封装 Caffeine 与 Redis 的结合使用逻辑 |
| xiaoyang-common-mybatisplus | MyBatis Plus 公共配置 |
| xiaoyang-common-rabbitmq | RabbitMQ 消息队列公共配置 |
| xiaoyang-common-email | 邮件发送：基于 Spring Mail，提供验证码等邮件发送能力 |

**核心工具类：**

- `JsonUtil`：对象与 JSON 字符串互转
- `PageUtil`：分页计算工具
- `BeanCopyUtil`：对象属性拷贝
- `AESUtil`：AES 加解密
- `TimestampUtil`：时间戳处理工具
- `RedisService`：Redis 模板服务类

### 6. xiaoyang-mstemplate（微服务模板）

标准微服务开发模板，包含最佳实践示例。

- Controller 层参数校验
- 全局异常处理
- 统一响应格式 `R<T>` 的使用
- 缓存、Redis、Redisson、RabbitMQ、线程池、Token 等能力的演示

## 快速开始

### 环境要求

- JDK 17+
- Maven 3.6+
- Docker & Docker Compose（用于启动中间件，可选）

> 中间件（MySQL / Nacos / Redis / RabbitMQ）推荐通过下方 Docker Compose 一键启动。

### 1. 启动中间件

```bash
# 一键启动 MySQL 8.4 + Nacos 2.2 + Redis 7.0 + RabbitMQ 3.12
docker compose -p flashcode -f deploy/dev/app/docker-compose-mid.yml up -d
```

该编排会自动完成以下初始化：

- 创建 `flashcode_nacos_dev`（Nacos 外接库）与 `flashcode_dev`（业务库）数据库
- 创建业务用户 `yskdev` / `ysk@123`
- 导入 Nacos 配置表结构（`deploy/dev/app/mysql/sql/nacos.sql`）

### 2. Nacos 配置

各服务通过 Nacos 配置中心加载共享配置，需在 Nacos 控制台（默认 `http://localhost:8848/nacos`，账号 `nacos` / `bite@123`）的命名空间 `flashcode-dev` 下创建以下 `data-id` 的配置：

| data-id | 说明 |
|---------|------|
| share-common-dev.yaml | 公共配置 |
| share-redis-dev.yaml | Redis 连接 |
| share-caffeine-dev.yaml | Caffeine 缓存 |
| share-mysql-dev.yaml | 数据库连接 |
| share-rabbitmq-dev.yaml | RabbitMQ 连接 |
| share-map-dev.yaml | 腾讯地图 Key |
| share-email-dev.yaml | 邮件服务器配置 |

> 也可根据实际环境修改各服务 `bootstrap.yml` 中的 Nacos 地址、命名空间与共享配置。

### 3. 启动服务

依次启动以下服务：

```bash
# 1. 启动网关服务（默认 8080）
mvn -pl xiaoyang-gateway spring-boot:run

# 2. 启动管理服务（默认 18083）
mvn -pl xiaoyang-admin/xiaoyang-admin-service spring-boot:run

# 3. 启动门户服务
mvn -pl xiaoyang-portal/xiaoyang-portal-service spring-boot:run

# 4. 启动文件服务（可选）
mvn -pl xiaoyang-file/xiaoyang-file-service spring-boot:run
```

### 4. 验证部署

服务启动后，通过网关访问接口验证部署是否成功：

```bash
# 管理员密码登录
curl -X POST http://localhost:8080/user/login \
  -H "Content-Type: application/json" \
  -d '{"userName": "admin", "password": "your_password"}'
```

## 项目结构

```
xiaoyang-framework-java/
├── xiaoyang-admin/                 # 管理服务（B 端）
│   ├── xiaoyang-admin-api/         # API 模块（DTO/VO/Feign 接口）
│   └── xiaoyang-admin-service/     # 服务实现模块
├── xiaoyang-portal/                # 门户服务（C 端）
│   ├── xiaoyang-portal-api/        # API 模块
│   └── xiaoyang-portal-service/    # 服务实现模块
├── xiaoyang-common/                # 公共组件
│   ├── xiaoyang-common-core/       # 核心工具
│   ├── xiaoyang-common-domain/     # 通用领域对象
│   ├── xiaoyang-common-security/   # 安全模块
│   ├── xiaoyang-common-redis/      # Redis 操作
│   ├── xiaoyang-common-cache/      # 缓存模块
│   ├── xiaoyang-common-mybatisplus/# MyBatis Plus 配置
│   ├── xiaoyang-common-rabbitmq/   # RabbitMQ 配置
│   └── xiaoyang-common-email/      # 邮件发送
├── xiaoyang-file/                  # 文件服务
│   ├── xiaoyang-file-api/          # API 模块
│   └── xiaoyang-file-service/      # 服务实现模块
├── xiaoyang-gateway/               # API 网关
├── xiaoyang-mstemplate/            # 微服务模板
└── deploy/                         # 部署配置（Docker Compose / SQL / Nacos）
```

## API 文档

### 统一响应格式 `R<T>`

| 字段 | 类型 | 说明 |
|------|------|------|
| code | int | 响应状态码（`200000` 表示成功，`4xxxxx` 表示业务错误） |
| msg | String | 响应消息 |
| data | T | 响应数据 |

### 常用接口

**管理服务（xiaoyang-admin）**

| 接口路径 | 方法 | 说明 |
|----------|------|------|
| `/user/login` | POST | 管理员密码登录 |
| `/user/add_enit` | POST | 新增 / 编辑用户 |
| `/user/list` | POST | 用户列表查询 |
| `/user/login_info/get` | GET | 获取当前登录用户信息 |
| `/app_user/list/search` | GET | C 端用户分页列表 |
| `/argument/add` | POST | 新增系统参数 |
| `/argument/list` | GET | 获取参数列表 |
| `/argument/edit` | PUT | 编辑系统参数 |
| `/dictionary_type/list` | GET | 获取字典类型列表 |
| `/dictionary_data/list` | GET | 获取字典数据列表 |
| `/map/city_list` | GET | 获取区域列表 |
| `/map/city_pinyin_list` | GET | 按拼音首字母分组城市列表 |
| `/map/city_hot_list` | GET | 获取热门城市 |
| `/map/region_children_list` | GET | 下级区划查询 |
| `/map/search` | POST | 地点搜索建议 |
| `/map/locate_city_by_location` | POST | 根据经纬度定位城市 |

**门户服务（xiaoyang-portal）**

| 接口路径 | 方法 | 说明 |
|----------|------|------|
| `/user/login/wechat` | POST | 微信注册 / 登录 |
| `/user/send_code` | GET | 发送邮箱验证码 |
| `/user/login/email` | POST | 邮箱注册 / 登录 |
| `/user/edit` | PUT | 编辑用户信息 |
| `/user/login_info/get` | GET | 获取当前登录用户信息 |
| `/user/logout` | DELETE | 退出登录 |

**文件服务（xiaoyang-file）**

| 接口路径 | 方法 | 说明 |
|----------|------|------|
| `/upload` | POST | 文件上传 |
| `/sign` | GET | 获取 OSS 预签名信息 |

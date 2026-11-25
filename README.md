# FlashCode

> 基于 Spring Boot 3 + Spring Cloud Alibaba + Spring AI 构建的 AI 应用生成与托管平台。
> 用一句话或一张草图，生成可预览、可编辑、可部署的 Web 应用。

## 项目简介

FlashCode 是一个 **AI 驱动的应用生成平台**。用户输入自然语言需求或上传设计草图后，平台会：

1. 由大模型生成结构化的**应用需求文档**；
2. 通过 **多 Agent 工作流**生成完整工程代码（HTML / Vue3 / Vue3 + Spring Boot）；
3. 自动完成依赖安装、前端构建、后端打包、预览发布；
4. 构建失败时自动进入**错误修复 Agent**，修复后重新构建；
5. 使用 Selenium 对预览页截图，上传至阿里云 OSS 作为应用封面；
6. 通过 **MCP (Model Context Protocol)** 工具将代码提交到 Gitee 仓库；
7. 支持可视化定点编辑、在线 VSCode 编辑、聊天历史记忆，以及基于 Docker 的一键部署。

平台同时保留了企业级微服务基础设施：Nacos 注册 / 配置中心、Gateway 统一鉴权、OpenFeign 服务调用、Redis 缓存与分布式锁、RabbitMQ 消息、MyBatis-Plus、统一响应与全局异常处理等。

## 功能特性

- **自然语言生成需求文档**：将一句需求扩写为 Markdown 结构化的应用需求文档。
- **多模态草图生成**：支持上传设计草图（如 [`mutilmodel/ui.png`](mutilmodel/ui.png)）作为视觉输入生成应用。
- **三类应用生成**：单页 HTML、Vue3 工程、Vue3 + Spring Boot 前后端工程。
- **两阶段代码生成**：先规划文件清单，再分批生成内容，并自动补齐缺失文件，降低大模型输出截断风险。
- **多 Agent 自动构建与自修复**：基于 Spring AI Alibaba Graph 编排生成、构建、修复、截图、提交节点。
- **独立预览环境**：Nginx 按 `/preview/{appId}` 动态路由每个应用的 `dist` 产物，支持 SPA。
- **AI 可视化编辑**：基于 CSS 选择器对目标 DOM 做最小化定点修改，避免全量重写代码。
- **在线 IDE**：集成 code-server，用户可直接在浏览器中编辑应用代码。
- **一键部署**：为应用创建独立 Docker 容器（Nginx + 构建产物），动态分配端口并对外提供访问地址。
- **代码托管**：通过 MCP Gitee Server 提交 / 拉取用户应用代码。
- **用户体系**：管理员密码登录，C 端支持微信、邮箱验证码注册登录，JWT + Redis 会话校验。
- **可观测性**：Actuator + Micrometer + Prometheus + Grafana，记录用户 / 应用 / 模型维度的 Token 消耗与上下文使用率。

## 技术栈

| 类别 | 技术选型 |
|------|----------|
| 语言 / 运行时 | Java 21 |
| 核心框架 | Spring Boot 3.3.3、Spring Cloud 2023.0.3、Spring Cloud Alibaba 2023.0.1.2 |
| AI 框架 | Spring AI 1.1.2、Spring AI Alibaba 1.1.2.0、Spring AI Alibaba Graph |
| 大模型 | 阿里云百炼 DashScope（Qwen 系列，支持多模态） |
| RAG / 向量库 | Milvus 3.0.6（Spring AI `VectorStore` + `QuestionAnswerAdvisor`） |
| MCP | Spring AI MCP Server（WebFlux）/ MCP Client |
| 注册 / 配置中心 | Nacos 2.2.2 |
| API 网关 | Spring Cloud Gateway |
| 服务调用 | OpenFeign + Spring Cloud LoadBalancer |
| ORM | MyBatis-Plus 3.5.7 |
| 数据库 | MySQL 8.4 |
| 缓存 | Redis 7.0（Spring Data Redis）+ Caffeine（二级缓存） |
| 分布式锁 | Redisson 3.29.0 |
| 消息队列 | RabbitMQ 3.12 |
| 文件存储 | 阿里云 OSS |
| 容器编排 | Docker / Docker Compose + docker-java 3.3.6 |
| 页面截图 | Selenium 4.33 + Chromium / ChromeDriver |
| 反向代理 | Nginx 1.24 |
| 在线编辑器 | code-server 4.99 |
| 监控 | Spring Boot Actuator、Micrometer、Prometheus 2.47、Grafana 10.2 |
| 其他 | JWT、Hutool 5.8.25、Lombok |

## 系统架构

```text
                           ┌──────────────────────────────┐
                           │        浏览器 / 前端          │
                           └──────────────┬───────────────┘
                                          │
        ┌─────────────────────────────────┼─────────────────────────────────┐
        │                                 │                                 │
┌───────▼────────┐              ┌─────────▼─────────┐              ┌────────▼─────────┐
│ Nginx :19080   │              │ code-server :8080 │              │ 预览 Nginx :80    │
│ 前端静态资源    │              │ 在线 VSCode 编辑   │              │ /preview/{appId} │
│ /admin /portal │              └───────────────────┘              └────────┬─────────┘
│ /file /preview │                                                        │
└───────┬────────┘                                                ┌───────▼────────┐
        │                                                         │ 用户应用 dist   │
        │                                                         │ / 应用容器      │
┌───────▼──────────┐                                                  └────────────────┘
│ xiaoyang-gateway │  JWT 鉴权 · 路由转发 · 白名单 · 异常处理
└───┬─────────┬────┴───────────────┬─────────────────────┐
    │         │                    │                     │
┌───▼─────┐ ┌─▼──────────┐  ┌──────▼──────┐     ┌────────▼─────────────┐
│ admin   │ │ portal     │  │ file        │     │ mcp-gitee-server     │
│ 管理服务 │ │ AI 生成核心 │  │ 文件服务     │     │ Gitee 代码提交/拉取   │
└───┬─────┘ └─┬────┬─────┘  └──────┬──────┘     └──────────────────────┘
    │         │    │               │
    │         │    └───────┐       │
┌───▼─────────▼───┐ ┌──────▼───────▼──┐  ┌──────────────┐  ┌──────────────┐
│ MySQL / Redis   │ │ RabbitMQ / Nacos │  │ Milvus       │  │ 阿里云 OSS    │
│ Caffeine        │ │                  │  │ 向量检索      │  │ 截图 / 文件   │
└─────────────────┘ └──────────────────┘  └──────────────┘  └──────────────┘
```

## 模块说明

| 模块 | 说明 |
|------|------|
| `xiaoyang-portal` | **AI 应用生成核心服务**：需求文档、多 Agent 生成、构建预览、应用编辑 / 部署、聊天历史、C 端用户 |
| `xiaoyang-admin` | 管理服务：管理员、C 端用户、系统参数、字典、地图服务 |
| `xiaoyang-file` | 文件服务：阿里云 OSS 上传、预签名 URL |
| `xiaoyang-gateway` | API 网关：JWT 鉴权、路由转发、白名单、统一异常处理 |
| `xiaoyang-mcp-gitee-server` | MCP Server：以工具形式提供 Gitee 文件提交与代码拉取能力 |
| `xiaoyang-common` | 公共组件：core / domain / security / redis / cache / mybatisplus / rabbitmq / email |
| `deploy` | 部署配置：Docker Compose、SQL 初始化、Nginx、证书、预览 / 部署容器配置 |

### 1. xiaoyang-portal（AI 应用生成服务）

C 端核心服务，承载平台的 AI 能力与业务主流程。

**主要能力：**

- **需求文档生成**（`RequirementsServiceImpl`）
  - 输入自然语言需求，输出 Markdown 结构化的应用需求文档
  - 自动创建应用记录并解析应用名称、描述
- **应用生成**（`FlashCodeController`、`AgentController`）
  - `POST /flash/app/generate`：根据需求文档一次性生成应用
  - `POST /agent/flash/app/generate`：多 Agent 工作流生成，支持上传草图（多模态）
  - 两阶段生成：`AppCodeGenerator` 先规划文件清单，再按批生成，并自动补齐缺失文件
  - `VueProjectValidator` 校验路由引用的组件是否齐全，缺文件时让模型补齐
- **AI 编辑**
  - `PUT /flash/apps/edit`：根据 CSS 选择器 + 修改指令做 DOM 定点修改
  - `POST /flash/apps/vscode/edit`：返回 code-server 在线编辑地址
  - `POST /flash/app/complete-edit`：将在线编辑后的代码同步到 Gitee 并重新构建
- **应用部署**
  - `POST /flash/apps/deploy`：创建独立 Docker 容器，挂载 Nginx 配置与应用产物，动态分配端口
- **应用浏览**
  - 案例中心 / 我的应用、应用详情、聊天历史分页查询
  - 应用详情使用 Redis 缓存（TTL 10 分钟），并在构建 / 部署后主动失效
- **会话记忆**（`RedisDbChatMemoryConfig`）
  - 自定义 Spring AI `ChatMemory`：会话消息写入 Redis 与 MySQL `chat_history`
  - 支持最大消息数、TTL、单条内容长度限制

### 2. xiaoyang-admin（管理服务）

默认端口 `18083`，提供平台基础管理能力。

- **管理员** `/sys_user`：密码登录、新增 / 编辑、列表、当前登录用户
- **C 端用户** `/app_user`：按 openId / 邮箱注册与查询、编辑、ID 查询、列表
- **系统参数** `/argument`：Key-Value 参数的新增、编辑、列表
- **字典** `/dictionary_type`、`/dictionary_data`：字典类型与字典数据管理
- **地图** `/map`：省市区查询、拼音首字母分组、热门城市、地点搜索、经纬度定位城市
  - 区域数据使用 Redis + Caffeine 二级缓存

### 3. xiaoyang-file（文件服务）

- 阿里云 OSS 文件上传（UUID 命名 + 路径前缀）
- 生成 OSS 预签名信息，支持前端直传
- `OSSProperties` 从 Nacos 动态刷新，通过 `storage.type=oss` 条件装配

### 4. xiaoyang-gateway（API 网关）

- `AuthFilter`：全局 JWT 认证过滤器，校验 `Authorization: Bearer <token>`，并校验 Redis 登录态
- 将用户信息写入下游请求头：`user_key`、`user_id`、`username`、`user_from`
- 白名单：`security.ignore.whites`
- `GatewayExceptionHandler`：网关层统一异常处理

### 5. xiaoyang-mcp-gitee-server（MCP Gitee 服务）

基于 Spring AI MCP Server（WebFlux）实现，将 Gitee 操作暴露为 MCP 工具：

| 工具 | 说明 |
|------|------|
| `commitFile` | 批量提交文件到 Gitee 仓库，已存在则更新，不存在则新建 |
| `pullUserAppCode` | 按 `appId` 从仓库目录递归拉取用户代码到本地 |

门户服务通过 MCP Client 调用这些工具，完成代码提交与同步；超长文件会绕过模型输出，直接调用工具提交。

### 6. xiaoyang-common（公共组件）

| 子模块 | 功能 |
|--------|------|
| `common-core` | 分页、Bean 拷贝、JSON、AES、BCrypt、线程池、Servlet 等工具 |
| `common-domain` | 统一响应 `R<T>`、响应码、分页对象、Token VO、常量 |
| `common-security` | JWT 生成 / 解析、Token 服务、全局异常处理 |
| `common-redis` | Redis 操作封装、Redisson 分布式锁 |
| `common-cache` | Caffeine 二级缓存配置 |
| `common-mybatisplus` | MyBatis-Plus 公共配置 |
| `common-rabbitmq` | RabbitMQ 公共配置 |
| `common-email` | 邮件发送与邮箱校验 |

## 多 Agent 应用生成工作流

工作流基于 Spring AI Alibaba Graph 构建（`MultiAgentWorkflow`）：

```text
START
  │
  ▼
AppGenerationAgent            生成应用代码 / 解析 FILE 块 / 落盘
  │
  ▼
BuildPreviewAgent             安装依赖、构建、发布预览
  │
  ├── 成功 ──► AppScreenshotAgent ──► CodeCommitAgent ──► END
  │                  ▲                    （提交 Gitee）
  │                  │
  └── 失败 ──► ErrorFixAgent
                   │
                   ├── 修复成功 ──► AppScreenshotAgent（回到上方链路）
                   └── 修复失败 ──► END
```

| 节点 | 职责 |
|------|------|
| `AppGenerationAgent` | 构造提示词调用大模型，解析 `APP_TYPE` 与 `FILE:` 文件块并写入本地 |
| `BuildPreviewAgent` | HTML 直接发布；Vue 执行 `npm install && npm run build`；Spring Boot 执行 `mvn package` 并在预览容器中启动 jar |
| `ErrorFixAgent` | 将构建错误与关键源码回传模型，生成修复后的完整文件 |
| `AppScreenshotAgent` | Selenium 打开预览页截图，压缩后上传 OSS 并写入应用封面 |
| `CodeCommitAgent` | 通过 MCP 工具将代码提交至 Gitee |

**应用类型**

| 值 | 类型 | 生成内容 |
|----|------|----------|
| `0` | `HTML` | 单个 `index.html`，原生 HTML/CSS/JS |
| `1` | `VUE3` | Vue 3 + Vite + Vue Router 标准工程 |
| `2` | `VUE3_SPRING` | `frontend/`（Vue3）+ `backend/`（Spring Boot 3 / JDK 21） |

## 目录结构

```text
flashcode/
├── xiaoyang-gateway/                 # API 网关
├── xiaoyang-admin/                   # 管理服务
│   ├── xiaoyang-admin-api/           # DTO / VO / Feign 接口
│   └── xiaoyang-admin-service/       # 服务实现
├── xiaoyang-portal/                  # 门户服务（AI 生成核心）
│   ├── xiaoyang-portal-api/          # API 模块
│   └── xiaoyang-portal-service/      # 服务实现
│       └── .../flash/
│           ├── agent/                # 多 Agent 工作流与节点
│           ├── advisor/              # Token 用量与上下文监控
│           ├── config/               # ChatClient / Docker / 会话记忆 / 向量库
│           ├── controller/           # 应用、生成、部署、聊天历史
│           ├── service/              # 业务服务
│           └── utils/                # 代码生成、构建、截图、解析工具
├── xiaoyang-file/                    # 文件服务
│   ├── xiaoyang-file-api/
│   └── xiaoyang-file-service/
├── xiaoyang-mcp-gitee-server/        # MCP Gitee 工具服务
├── xiaoyang-common/                  # 公共组件（8 个子模块）
├── deploy/
│   ├── dev/                          # 开发环境
│   │   ├── app/                      # Docker Compose、Nginx、Nacos、Redis、证书
│   │   │   └── userapp/              # 预览 / 部署应用容器与 Nginx 配置
│   │   └── res/sql/                  # 业务库建表与初始化数据
│   └── test/                         # 测试环境
├── mutilmodel/                       # 多模态草图示例
└── pom.xml                           # 聚合工程
```

## 快速开始

### 环境要求

| 依赖 | 版本 |
|------|------|
| JDK | 21+ |
| Maven | 3.9+ |
| Docker | 24+，Docker Compose v2 |
| Node.js | 20（构建生成的 Vue 应用；门户运行镜像已内置） |
| Chromium / ChromeDriver | Selenium 截图需要（门户镜像已内置） |

### 1. 启动中间件

```bash
docker compose -p flashcode -f deploy/dev/app/docker-compose-mid.yml up -d
```

该编排包含：

| 服务 | 端口 | 说明 |
|------|------|------|
| MySQL | 3306 | 自动创建 `flashcode_nacos_dev`、`flashcode_dev` 及业务用户 |
| Nacos | 8848 / 9848 / 9849 | 注册中心 + 配置中心 |
| Redis | 6379 | 缓存、会话、聊天记忆 |
| RabbitMQ | 5672 / 15672 | 消息队列（管理台 15672） |
| Milvus | 19530 / 9091 | 向量数据库（含 etcd、MinIO、Attu） |
| Nginx | 19080 | 平台前端与网关反向代理 |
| 预览 Nginx | 80 | 用户应用预览 |
| code-server | 8080 | 在线 VSCode 编辑 |
| Prometheus / Grafana | 9090 / 3001 | 监控与可视化 |

初始化完成后，导入业务表结构（`db.sql` / `flash.sql` 不会被 Compose 自动执行）：

```bash
# 系统表（用户、区域、参数、字典等）
docker exec -i mysql mysql -uroot -p'ysk@123' flashcode_dev < deploy/dev/res/sql/db.sql

# AI 应用表（app、chat_history）
docker exec -i mysql mysql -uroot -p'ysk@123' flashcode_dev < deploy/dev/res/sql/flash.sql
```

> `db.sql` 中同时包含 `flashcode_dev` 与 `flashcode_test` 两段数据，导入前请按目标环境确认 `use` 语句，只执行对应数据库的部分。

### 2. 配置 Nacos

访问 `http://localhost:8848/nacos`（开发环境默认账号见下方表格），在命名空间 `flashcode-dev` 下创建配置。

**共享配置（各服务通过 `shared-configs` 加载）**

| data-id | 使用方 | 说明 |
|---------|--------|------|
| `share-common-dev.yaml` | 网关 | 公共配置（含网关路由等） |
| `share-redis-dev.yaml` | 网关 / 管理 / 门户 / 文件 | Redis 连接 |
| `share-caffeine-dev.yaml` | 管理 / 门户 / 文件 | Caffeine 缓存 |
| `share-mysql-dev.yaml` | 管理 / 门户 | MySQL 连接 |
| `share-rabbitmq-dev.yaml` | 管理 / 门户 / 文件 | RabbitMQ 连接 |
| `share-map-dev.yaml` | 管理 / 门户 | 腾讯地图 Key |
| `share-email-dev.yaml` | 门户 | 邮件服务器配置 |

**服务自身配置**

各服务会按 `spring.application.name` 自动加载对应配置，如 `xiaoyang-portal-dev.yaml`、`xiaoyang-admin-dev.yaml`、`xiaoyang-gateway-dev.yaml`、`xiaoyang-file-dev.yaml`、`xiaoyang-mcp-gitee-server-dev.yaml`。

**门户服务关键配置**

| 配置项 | 说明 |
|--------|------|
| `spring.ai.dashscope.api-key` | 百炼 DashScope API Key |
| `spring.ai.dashscope.chat.options.model` | 对话模型（如 `qwen-max` / 多模态模型） |
| `spring.ai.context-window.coder` | 上下文窗口大小，用于计算上下文使用率 |
| `spring.ai.vectorstore.milvus.*` | Milvus 向量库连接配置 |
| `spring.ai.mcp.client.*` | MCP 客户端配置，用于连接 `xiaoyang-mcp-gitee-server` |
| `app.preview.host` / `app.preview.container-name` | 预览访问前缀、预览容器名 |
| `app.deploy.host` / `app.deploy.deployPath` / `app.deploy.nginxPath` | 应用部署域名与挂载路径 |
| `app.imageName` / `app.deploy.containerName` | 用户应用镜像与容器名前缀 |
| `app.generate.batch-files` / `app.generate.max-token` | 分批生成文件数、单次最大输出 Token |
| `docker.host` | Docker 地址，推荐 `unix:///var/run/docker.sock` |
| `gitee.user-code.owner` / `rpo` / `branch` | 用户代码仓库信息 |
| `gitee.commit.batch-chars` / `single-file-chars` / `max-token` | MCP 提交分批与超长文件阈值 |
| `vscode.host` / `vscode.port` | code-server 访问地址 |
| `chat.memory.max-messages` / `ttl` / `max-content-length` | 会话记忆条数、过期时间、单条长度上限 |

> MCP Gitee 服务需配置 `gitee.api-base-url=https://gitee.com/api/v5` 与 `gitee.access-token`。
> 文件服务需配置 `storage.type=oss` 及 `oss.*`（endpoint、bucket、AK/SK 等）。

### 3. 启动服务

建议按「网关 → 管理 → 文件 → MCP → 门户」顺序启动。先在根目录构建全部模块：

```bash
mvn clean package -DskipTests
```

然后启动各服务：

```bash
# 网关
java -jar xiaoyang-gateway/target/xiaoyang-gateway.jar

# 管理服务（默认 18083）
java -jar xiaoyang-admin/xiaoyang-admin-service/target/xiaoyang-admin-service.jar

# 文件服务
java -jar xiaoyang-file/xiaoyang-file-service/target/xiaoyang-file-service.jar

# MCP Gitee 服务
java -jar xiaoyang-mcp-gitee-server/target/xiaoyang-mcp-gitee-server.jar

# 门户服务（AI 生成核心）
java -jar xiaoyang-portal/xiaoyang-portal-service/target/xiaoyang-portal-service.jar
```

开发阶段也可以直接在 IDE 中运行各服务的启动类，或使用：

```bash
mvn -pl xiaoyang-portal/xiaoyang-portal-service spring-boot:run
```

> 使用 `-pl` 方式启动前，需确保 `xiaoyang-common`、`xiaoyang-admin-api` 等依赖模块已安装到本地 Maven 仓库（或直接在 IDE 中运行启动类）。
> 门户、文件、网关的端口以 Nacos 配置为准；管理服务默认 `18083`，MCP 服务在 Docker 部署配置中映射 `19090`。

### 4. 验证

```bash
# 管理员登录（password 需由前端使用 AES 加密后传输）
curl -X POST http://localhost:18083/sys_user/login \
  -H "Content-Type: application/json" \
  -d '{"phone": "18888888888", "password": "<AES 加密后的密码>"}'
```

登录成功后返回：

```json
{
  "code": 200000,
  "msg": "操作成功",
  "data": {
    "accessToken": "eyJhbGciOiJIUzUxMiJ9...",
    "expires": 720
  }
}
```

`expires` 单位为分钟（默认 720 分钟）。后续请求携带 `Authorization: Bearer <accessToken>` 通过网关访问。

## API 概览

### 统一响应格式 `R<T>`

| 字段 | 类型 | 说明 |
|------|------|------|
| `code` | int | 响应码，`200000` 表示成功；`4xxxxx` 业务 / 鉴权错误；`5xxxxx` 服务错误 |
| `msg` | String | 响应消息 |
| `data` | T | 响应数据 |

常用响应码：`400000` 参数错误、`401000` 令牌为空、`401001` 令牌无效、`401003` 登录状态过期、`500000` 服务繁忙。

### 门户服务（AI 应用）

| 接口 | 方法 | 说明 |
|------|------|------|
| `/flash/requirements/generate` | POST | 根据输入生成需求文档（`input`） |
| `/flash/app/generate` | POST | 根据需求文档生成应用（`appId`、`appDoc`） |
| `/agent/flash/app/generate` | POST | 多 Agent 工作流生成，可选上传草图 `sketch` |
| `/flash/apps/edit` | PUT | AI 可视化定点编辑 |
| `/flash/apps/vscode/edit` | POST | 获取 code-server 编辑地址 |
| `/flash/app/complete-edit` | POST | 完成在线编辑并重新构建 |
| `/flash/apps/deploy` | POST | 部署应用到独立容器 |
| `/app/list` | POST | 案例中心（已部署应用） |
| `/app/my/list` | POST | 我的应用 |
| `/app/detail` | GET | 应用详情（`appId`） |
| `/app/chat/history/list` | POST | 应用聊天历史分页 |
| `/user/login/wechat` | POST | 微信登录 |
| `/user/send_code` | GET | 发送邮箱验证码（`email`） |
| `/user/login/email` | POST | 邮箱注册 / 登录 |
| `/user/edit` | PUT | 编辑用户信息 |
| `/user/login_info/get` | GET | 当前登录用户 |
| `/user/logout` | DELETE | 退出登录 |

### 管理服务

| 接口 | 方法 | 说明 |
|------|------|------|
| `/sys_user/login` | POST | 管理员登录（`phone` + AES 加密密码） |
| `/sys_user/add_enit` | POST | 新增 / 编辑管理员 |
| `/sys_user/list` | POST | 管理员列表 |
| `/sys_user/login_info/get` | GET | 当前登录管理员 |
| `/app_user/list/search` | GET | C 端用户分页 |
| `/argument/add` `/argument/list` `/argument/edit` | POST / GET / PUT | 系统参数 |
| `/dictionary_type/*` `/dictionary_data/*` | - | 字典类型与数据 |
| `/map/city_list` | GET | 区域列表 |
| `/map/city_pinyin_list` | GET | 按拼音首字母分组城市 |
| `/map/city_hot_list` | GET | 热门城市 |
| `/map/region_children_list` | GET | 下级区划 |
| `/map/search` | POST | 地点搜索建议 |
| `/map/locate_city_by_location` | POST | 经纬度定位城市 |

### 文件服务

| 接口 | 方法 | 说明 |
|------|------|------|
| `/upload` | POST | 上传文件到 OSS |
| `/sign` | GET | 获取 OSS 预签名信息 |

> 通过网关访问时，路径需带服务前缀，例如 `/admin/sys_user/login`、`/portal/flash/app/generate`、`/file/upload`。

## 可观测性

- 门户服务引入 `spring-boot-starter-actuator` 与 `micrometer-registry-prometheus`。
- `TokenUsageAdvisor` 在每次模型调用后记录：
  - 用户 / 应用 / 模型维度的输入、输出、总 Token 消耗；
  - 单次对话上下文使用率；
  - 指标通过 Prometheus 端点暴露（如 `/portal/actuator/prometheus`）。
- `deploy/dev/app/prometheus/conf/prometheus.yml` 已配置门户服务抓取任务，Grafana 可用于可视化展示。
- 日志按环境挂载到宿主机 `deploy/dev/data/flashcodedata/logs`。

## 部署

### Docker Compose 中间件

```bash
# 开发环境
docker compose -p flashcode -f deploy/dev/app/docker-compose-mid.yml up -d

# 测试环境
docker compose -p flashcode -f deploy/test/app/docker-compose-mid.yml up -d
```

数据统一挂载到 `deploy/{env}/data/flashcodedata/`：

```text
mysql/  nacos/  redis/  rabbitmq/  milvus/  prometheus/  grafana/
userapp/user-code/     # 用户代码（与 MCP、code-server 共享）
userapp/user-preview/  # 预览构建产物
userapp/user-deploy/   # 部署产物
logs/                  # 应用日志
```

### 应用镜像

各服务提供 `Dockerfile`，Maven 中配置了 `io.fabric8:docker-maven-plugin`，绑定在 `deploy` 阶段：

```bash
# 构建并部署（会 stop → build → start → push 远程 Docker）
mvn -pl xiaoyang-portal/xiaoyang-portal-service deploy
```

相关地址、镜像仓库、证书路径在根 `pom.xml` 的 `properties` 中统一配置（`dockerhost.addr`、`dockerregistry.*`、`nacos.addr`）。

### 用户应用容器

- **预览**：`flashcode-userapp-preview` 容器监听 80，Nginx 按 `/preview/{appId}` 提供 `user-preview/{appId}/dist`。
- **部署**：门户服务通过 docker-java 为每个应用创建容器，挂载 `user-deploy/{appId}` 与部署 Nginx 配置，端口在 `5000-7999` 范围动态分配。
- **Vue + Spring Boot**：前端构建产物由 Nginx 提供，后端 jar 在预览 / 部署容器内启动，Nginx 通过 `/{appId}/api/` 反向代理。

## 开发环境默认凭据

以下为 `deploy/dev` 中的默认值，**生产环境务必修改**：

| 组件 | 账号 / 密码 |
|------|-------------|
| MySQL | `root` / `ysk@123`；业务用户 `yskdev` / `ysk@123` |
| Nacos | `nacos` / `ysk@123` |
| RabbitMQ | `admin` / `ysk@123` |
| Grafana | `admin` / `ysk@123` |
| Milvus MinIO | `minioadmin` / `minioadmin` |
| 管理后台 | 种子数据昵称 `admin`，手机号 `18888888888`（数据库中为 AES 密文） |

> `db.sql` 中的管理员种子密码为 SHA-256 格式，而当前登录逻辑使用 BCrypt 校验。若初始化后无法登录，可用 `BCryptUtils.encryptPassword("新密码")` 生成密文并更新 `sys_user.password`。
> JWT 签名密钥目前定义在 `common-domain` 的 `TokenConstants` 中，正式部署前应改为环境变量或配置中心管理。

## 说明

- `README.en.md` 为旧版英文文档，尚未同步本次内容。
- 提交代码请勿携带本地 `.env`、证书、AK/SK 等敏感信息。

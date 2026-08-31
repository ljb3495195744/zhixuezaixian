# 智学在线教育平台（zhixue-online）

一个基于 **Spring Cloud 微服务架构** 的在线教育平台，覆盖课程、学习、考试、交易、支付、促销、AI 助手等完整业务链路。

## 项目简介

智学在线（zhixue-online）是一个企业级在线教育系统，采用前后端分离的微服务架构，服务间通过 Spring Cloud 生态协同工作，实现了服务注册发现、配置管理、API 网关、分布式事务、消息队列、任务调度、全文搜索、AI 智能问答等能力。

## 技术栈

| 类别 | 技术 |
|------|------|
| 基础框架 | Spring Boot 3.3.5 / Spring Cloud 2023.0.3 / Spring Cloud Alibaba 2023.0.3.2 |
| 语言 | Java 17 |
| 构建工具 | Maven |
| 注册中心 / 配置中心 | Nacos |
| API 网关 | Spring Cloud Gateway |
| 负载均衡 | Spring Cloud LoadBalancer |
| ORM | MyBatis Plus 3.5.9 |
| 数据库 | MySQL 8.0 |
| 缓存 / 分布式锁 | Redis + Redisson 3.13.6 |
| 搜索引擎 | Elasticsearch 7.12.1 |
| 消息队列 | RabbitMQ |
| 分布式事务 | Seata 1.5.1 |
| 任务调度 | XXL-Job 2.3.1 |
| 对象存储 | 阿里云 OSS / 腾讯云 COS |
| 视频点播 | 腾讯云 VOD |
| 支付 | 支付宝 / 微信支付 |
| AI | Spring AI 1.0.0-M6（通义千问 DashScope） |
| API 文档 | Knife4j（OpenAPI 3） |

## 模块结构

| 模块 | 服务名 | 端口 | 职责 |
|------|--------|------|------|
| tj-gateway | gateway-service | 10010 | API 网关，统一入口、认证鉴权、限流 |
| tj-auth | auth-service | 8081 | 认证服务，登录鉴权、JWT 令牌、权限管理 |
| tj-user | user-service | 8082 | 用户服务，用户与学员信息管理 |
| tj-search | search-service | 8083 | 搜索服务，课程全文搜索 |
| tj-media | media-service | 8084 | 媒资服务，图片、视频文件上传与管理 |
| tj-message | message-service | 8085 | 消息服务，站内信、通知、短信 |
| tj-course | course-service | 8086 | 课程服务，课程、目录、师资管理 |
| tj-pay | pay-service | 8087 | 支付服务，微信/支付宝支付、退款 |
| tj-trade | trade-service | 8088 | 交易服务，购物车、订单管理 |
| tj-exam | exam-service | 8089 | 考试服务，题库、试卷、在线考试 |
| tj-learning | learning-service | 8090 | 学习服务，学习记录、进度上报 |
| tj-remark | remark-service | 8091 | 评价服务，课程评价、互动 |
| tj-promotion | promotion-service | 8092 | 促销服务，优惠券、营销活动 |
| tj-data | data-service | 8093 | 数据服务，数据统计与分析 |
| tj-aigc | aigc-service | 8094 | AI 服务，智能问答、课程推荐多智能体 |
| tj-common | - | - | 公共模块，通用工具、自动配置 |
| tj-api | - | - | 对外 API 定义模块 |

## 目录结构

```
zhixue-online/
├── tj-gateway/     # API 网关
├── tj-auth/        # 认证服务（含 auth-common / auth-service / resource-sdk / gateway-sdk）
├── tj-user/        # 用户服务
├── tj-course/      # 课程服务
├── tj-learning/    # 学习服务
├── tj-exam/        # 考试服务
├── tj-trade/       # 交易服务
├── tj-pay/         # 支付服务
├── tj-message/     # 消息服务
├── tj-media/       # 媒资服务
├── tj-search/      # 搜索服务
├── tj-promotion/   # 促销服务
├── tj-remark/      # 评价服务
├── tj-data/        # 数据服务
├── tj-aigc/        # AI 智能服务
├── tj-common/      # 公共模块
├── tj-api/         # API 定义模块
├── docs/           # 项目文档（技术架构、面试准备等）
└── pom.xml         # 父工程
```

## 快速开始

### 环境要求

- JDK 17+
- Maven 3.8+
- MySQL 8.0
- Redis
- Nacos 2.x
- RabbitMQ
- Elasticsearch 7.x
- Seata（可选，分布式事务）

### 中间件准备

启动项目前，需要先准备并启动以下中间件，并在 Nacos 中配置各服务的共享配置（数据库、Redis、MQ 等连接信息）：

1. **Nacos**（注册中心 + 配置中心）
2. **MySQL**（各业务库：tj_user、tj_course、tj_trade、tj_pay 等）
3. **Redis**
4. **RabbitMQ**
5. **Elasticsearch**（课程搜索）

### 配置说明

各服务配置位于 `src/main/resources/` 下：

- `application.yml`：服务基础配置（端口、服务名、Swagger 等）
- `application-local.yml` / `application-dev.yml` / `application-test.yml`：多环境配置，通过 `spring.profiles.active` 切换
- 数据库、Redis、MQ 等共享配置通过 Nacos 配置中心统一管理

> ⚠️ **敏感配置均通过环境变量或 Nacos 注入，请勿在代码中硬编码密钥。**

### 启动步骤

1. 启动 Nacos、MySQL、Redis、RabbitMQ、Elasticsearch 等中间件
2. 在 Nacos 配置中心导入各服务的共享配置（shared-spring.yaml、shared-redis.yaml、shared-mybatis.yaml 等）
3. 设置所需的环境变量（密钥类配置，见下方「密钥配置」）
4. 编译打包：

```bash
mvn clean package -DskipTests
```

5. 按依赖顺序启动各服务（建议先启动 gateway、auth，再启动业务服务）

### 密钥配置

以下敏感配置需通过环境变量注入，项目中已做脱敏处理：

| 环境变量 | 说明 |
|----------|------|
| `ALI_SMS_ACCESS_ID` / `ALI_SMS_ACCESS_SECRET` | 阿里云短信 AccessKey |
| `ALIPAY_APP_ID` / `ALIPAY_MERCHANT_PRIVATE_KEY` / `ALIPAY_PUBLIC_KEY` | 支付宝支付配置 |
| `WX_APP_ID` / `WX_MCH_ID` / `WX_MCH_SERIAL_NO` / `WX_PRIVATE_KEY` / `WX_API_V3_KEY` | 微信支付配置 |
| `TENCENT_SECRET_ID` / `TENCENT_SECRET_KEY` / `TENCENT_APP_ID` | 腾讯云密钥 |
| `TENCENT_COS_BUCKET` / `TENCENT_VOD_URL_KEY` | 腾讯云 COS / VOD 配置 |
| `JKS_PASSWORD` / `JKS_SECRET` | 证书库（KeyStore）密码 |
| `AES_KEY` / `AES_IV` | 促销模块 AES 加解密密钥 |
| `PAY_NOTIFY_HOST` | 支付回调公网地址 |

## 核心能力

- **认证鉴权**：JWT 令牌 + RBAC 权限模型，网关层统一鉴权拦截
- **分布式事务**：Seata AT 模式，保证订单、支付等跨服务数据一致性
- **消息驱动**：RabbitMQ 异步解耦、削峰填谷、最终一致性
- **分布式锁**：Redisson，防止重复下单、库存扣减等并发问题
- **全文搜索**：Elasticsearch 课程搜索，结果高亮
- **任务调度**：XXL-Job 分布式定时任务
- **AI 智能助手**：基于 Spring AI + 通义千问的多智能体协作（路由、推荐、咨询、购买、知识问答）
- **对象存储 / 视频点播**：阿里云 OSS、腾讯云 COS + VOD

## 文档

更多详细内容见 `docs/` 目录：

- 技术架构文档
- 项目亮点文档
- 面试准备文档
- tj-aigc 模块技术文档

## 许可证

本项目仅供学习交流使用。

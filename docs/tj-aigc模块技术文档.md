# tj-aigc模块技术文档

## 1. 模块概述

tj-aigc是智学在线项目中的AI生成内容(AIGC)服务模块,负责处理智能对话、课程推荐、课程咨询、课程购买等AI相关功能。该模块基于Spring AI框架,集成了阿里云通义千问(DashScope)和OpenAI等大模型服务,实现了多智能体协作的对话系统。

### 1.1 核心功能

- **智能对话**: 支持流式和非流式两种对话模式
- **多智能体路由**: 根据用户意图自动路由到不同的专业智能体
- **课程推荐**: 基于用户需求和课程信息进行智能推荐
- **课程咨询**: 回答用户关于课程的咨询问题
- **课程购买**: 辅助用户完成课程购买流程
- **知识讲解**: 提供课程知识的详细讲解
- **会话管理**: 支持会话创建、历史记录查询、会话分组等功能
- **记忆管理**: 基于Redis的对话历史记忆功能

### 1.2 技术栈

| 技术 | 版本 | 用途 |
|------|------|------|
| Spring Boot | 3.x | 应用框架 |
| Spring AI | 1.0.0-M6.1 | AI集成框架 |
| Spring Cloud Alibaba | - | 微服务组件 |
| Nacos | - | 配置中心和服务发现 |
| Redis | - | 对话历史存储 |
| MySQL | - | 会话数据持久化 |
| MyBatis Plus | - | ORM框架 |
| Elasticsearch | 8.15.5 | 向量存储和检索 |
| DashScope SDK | 2.19.0 | 阿里云通义千问SDK |
| OpenCC4j | 1.8.0 | 中文简繁转换 |

## 2. 架构设计

### 2.1 整体架构

```
┌─────────────────────────────────────────────────────────────┐
│                         前端应用                              │
└────────────────────┬────────────────────────────────────────┘
                     │ HTTP/WebSocket
┌────────────────────▼────────────────────────────────────────┐
│                    ChatController                            │
│              (对话控制器 - REST API)                         │
└────────────────────┬────────────────────────────────────────┘
                     │
┌────────────────────▼────────────────────────────────────────┐
│                  AgentServiceImpl                            │
│              (智能体服务 - 路由协调)                          │
└─────┬──────────────────────────────────────────┬───────────┘
      │                                          │
┌─────▼──────────┐    ┌─────────────────────────▼──────────┐
│  RouteAgent    │    │      其他专业智能体                  │
│  (路由智能体)   │    │  - RecommendAgent (推荐)            │
│                │    │  - BuyAgent (购买)                  │
│  意图识别      │    │  - ConsultAgent (咨询)              │
│  智能体分发    │    │  - KnowledgeAgent (知识讲解)        │
└────────────────┘    └──────────────────────────────────────┘
      │                                          │
      └──────────────┬───────────────────────────┘
                     │
┌────────────────────▼────────────────────────────────────────┐
│              AbstractAgent (抽象智能体)                      │
│  - 流式处理 (processStream)                                  │
│  - 非流式处理 (process)                                      │
│  - 记忆管理 (RedisChatMemory)                                │
│  - 工具调用 (CourseTools, OrderTools)                        │
│  - Advisor增强 (日志、记忆优化等)                            │
└────────────────────┬────────────────────────────────────────┘
                     │
┌────────────────────▼────────────────────────────────────────┐
│                Spring AI ChatClient                         │
│              (AI对话客户端 - 核心引擎)                       │
└────────────────────┬────────────────────────────────────────┘
                     │
      ┌──────────────┼──────────────┐
      │              │              │
┌─────▼──────┐ ┌────▼──────┐ ┌────▼──────────┐
│ DashScope  │ │  OpenAI   │ │ Elasticsearch │
│ (通义千问)  │ │  (GPT)    │ │  (向量存储)    │
└────────────┘ └───────────┘ └───────────────┘
```

### 2.2 模块分层

```
tj-aigc/
├── agent/                    # 智能体层
│   ├── Agent.java           # 智能体接口
│   ├── AbstractAgent.java   # 抽象智能体基类
│   ├── RouteAgent.java      # 路由智能体
│   ├── RecommendAgent.java  # 推荐智能体
│   ├── BuyAgent.java        # 购买智能体
│   ├── ConsultAgent.java    # 咨询智能体
│   └── KnowledgeAgent.java  # 知识讲解智能体
│
├── config/                   # 配置层
│   ├── SpringAIConfig.java  # Spring AI配置
│   ├── AIProperties.java    # AI属性配置
│   ├── DashScopeProperties.java  # 通义千问配置
│   ├── SystemPromptConfig.java  # 系统提示词配置
│   ├── SessionProperties.java    # 会话属性配置
│   └── ToolResultHolder.java     # 工具结果持有器
│
├── service/                  # 服务层
│   ├── ChatService.java     # 对话服务接口
│   ├── ChatSessionService.java # 会话服务接口
│   ├── AudioService.java    # 音频服务接口
│   ├── impl/
│   │   ├── ChatServiceImpl.java      # 对话服务实现
│   │   ├── ChatSessionServiceImpl.java # 会话服务实现
│   │   ├── AgentServiceImpl.java    # 智能体服务实现
│   │   ├── OpenAIAudioServiceImpl.java # 音频服务实现
│   │   └── AppAgentChatService.java   # 应用智能体服务
│
├── controller/               # 控制器层
│   ├── ChatController.java  # 对话控制器
│   ├── SessionController.java # 会话控制器
│   ├── AudioController.java # 音频控制器
│   └── EmbeddingController.java # 嵌入向量控制器
│
├── tools/                    # 工具层
│   ├── CourseTools.java     # 课程工具
│   ├── OrderTools.java      # 订单工具
│   └── result/              # 工具结果对象
│       ├── CourseInfo.java
│       └── PrePlaceOrder.java
│
├── memory/                   # 记忆管理层
│   ├── RedisChatMemory.java # Redis聊天记忆
│   ├── RedisMessage.java    # Redis消息
│   ├── MyAssistantMessage.java # 自定义助手消息
│   └── MessageUtil.java     # 消息工具类
│
├── advisor/                  # 增强器层
│   └── RecordOptimizationAdvisor.java # 记录优化增强器
│
├── dto/                      # 数据传输对象
│   └── ChatDTO.java
│
├── vo/                       # 视图对象
│   ├── ChatEventVO.java     # 聊天事件VO
│   ├── ChatSessionVO.java   # 聊天会话VO
│   ├── MessageVO.java       # 消息VO
│   ├── SessionVO.java       # 会话VO
│   └── TemplateVO.java      # 模板VO
│
├── entity/                   # 实体类
│   └── ChatSession.java     # 聊天会话实体
│
├── enums/                    # 枚举类
│   ├── AgentTypeEnum.java   # 智能体类型枚举
│   ├── ChatEventTypeEnum.java # 聊天事件类型枚举
│   └── MessageTypeEnum.java # 消息类型枚举
│
├── mapper/                   # 数据访问层
│   └── ChatSessionMapper.java # 会话Mapper
│
└── constants/                # 常量定义
    └── Constant.java         # 常量类
```

## 3. 核心组件详解

### 3.1 智能体(Agent)系统

#### 3.1.1 Agent接口

Agent接口定义了所有智能体的核心能力:

- **processStream()**: 处理流式请求,返回响应式事件流
- **process()**: 处理标准请求,返回最终结果字符串
- **getAgentType()**: 获取智能体类型标识
- **stop()**: 停止指定会话的处理
- **systemMessage()**: 获取系统提示信息模板
- **tools()**: 获取工具列表
- **advisors()**: 获取增强器列表

#### 3.1.2 AbstractAgent抽象类

AbstractAgent实现了Agent接口,提供了智能体的通用功能:

- **流式处理**: 使用Reactor的Flux实现流式响应
- **状态管理**: 使用ConcurrentHashMap管理生成状态
- **中断处理**: 支持用户中断生成并保存历史记录
- **记忆管理**: 集成RedisChatMemory进行对话历史管理
- **工具上下文**: 支持工具调用的上下文传递

#### 3.1.3 具体智能体

| 智能体 | 类型 | 功能 | 工具 | Advisor |
|--------|------|------|------|---------|
| RouteAgent | ROUTE | 意图识别和路由 | 无 | 无 |
| RecommendAgent | RECOMMEND | 课程推荐 | CourseTools | QuestionAnswerAdvisor |
| BuyAgent | BUY | 课程购买 | OrderTools | 无 |
| ConsultAgent | CONSULT | 课程咨询 | 无 | QuestionAnswerAdvisor |
| KnowledgeAgent | KNOWLEDGE | 知识讲解 | 无 | QuestionAnswerAdvisor |

### 3.2 配置系统

#### 3.2.1 SpringAIConfig

Spring AI的核心配置类,负责:

- **ChatClient配置**: 创建DashScope和OpenAI的ChatClient实例
- **Advisor配置**: 配置日志记录器、记忆管理器、记录优化器
- **重试监听器**: 自定义重试监听器管理Web属性
- **ChatMemory配置**: 配置Redis聊天记忆

#### 3.2.2 SystemPromptConfig

系统提示词配置类,支持从Nacos配置中心动态加载和热更新:

- **chatSystemMessage**: 通用对话系统提示词
- **routeAgentSystemMessage**: 路由智能体系统提示词
- **recommendAgentSystemMessage**: 推荐智能体系统提示词
- **buyAgentSystemMessage**: 购买智能体系统提示词
- **consultAgentSystemMessage**: 咨询智能体系统提示词
- **knowledgeAgentSystemMessage**: 知识讲解智能体系统提示词
- **textSystemMessage**: 文本处理系统提示词

使用AtomicReference保证线程安全,通过Nacos监听器实现热更新。

### 3.3 记忆管理系统

#### 3.3.1 RedisChatMemory

基于Redis的聊天记忆实现:

- **消息存储**: 使用Redis List存储序列化的消息
- **消息检索**: 支持按数量检索历史消息
- **消息清理**: 支持清空指定会话的消息
- **记录优化**: 提供optimization方法优化对话记录

#### 3.3.2 记忆优化机制

RecordOptimizationAdvisor实现了对话记录的智能优化:

- **路由优化**: 当路由智能体返回智能体名称时,删除中间转发消息
- **历史完整性**: 确保历史消息的完整性和准确性
- **执行时机**: 在ChatMemoryAdvisor之前执行

### 3.4 工具系统

#### 3.4.1 CourseTools

课程工具类,提供课程查询功能:

- **queryCourseById**: 根据课程ID查询课程信息
- **结果存储**: 将查询结果存储到ToolResultHolder
- **Feign调用**: 通过CourseClient调用课程服务

#### 3.4.2 OrderTools

订单工具类,提供预下单功能:

- **prePlaceOrder**: 根据课程ID列表生成预下单信息
- **用户身份**: 设置用户ID确保Feign调用成功
- **结果存储**: 将预下单结果存储到ToolResultHolder

### 3.5 服务层

#### 3.5.1 AgentServiceImpl

智能体服务实现,负责智能体路由和协调:

- **路由流程**: 
  1. 使用RouteAgent分析用户意图
  2. 根据分析结果选择对应的专业智能体
  3. 调用专业智能体处理请求
- **智能体查找**: 根据类型从Spring容器中查找对应的智能体Bean
- **文本处理**: 使用OpenAI处理纯文本任务

#### 3.5.2 ChatSessionService

会话服务,负责会话管理:

- **createSession**: 创建新会话,生成会话ID和示例
- **queryBySessionId**: 根据会话ID查询历史消息
- **update**: 更新会话标题和更新时间
- **queryHistorySession**: 查询历史会话,按时间分组
- **hotExamples**: 获取热门会话示例

### 3.6 控制器层

#### 3.6.1 ChatController

对话控制器,提供REST API:

- **POST /chat**: 流式对话接口,返回SSE流
- **POST /chat/stop**: 停止生成接口
- **POST /chat/text**: 文本对话接口
- **GET /chat/templates**: 获取对话模板

## 4. 数据流程

### 4.1 对话流程

```
用户提问
    ↓
ChatController.chat()
    ↓
AgentServiceImpl.chat()
    ↓
RouteAgent.process() - 意图识别
    ↓
获取智能体类型 (RECOMMEND/BUY/CONSULT/KNOWLEDGE)
    ↓
对应智能体.processStream()
    ↓
AbstractAgent.processStream()
    ↓
ChatClient.stream()
    ↓
Advisor链处理
    ├─ SimpleLoggerAdvisor - 日志记录
    ├─ MessageChatMemoryAdvisor - 记忆管理
    ├─ RecordOptimizationAdvisor - 记录优化
    └─ QuestionAnswerAdvisor - 向量检索
    ↓
工具调用 (可选)
    ├─ CourseTools.queryCourseById()
    └─ OrderTools.prePlaceOrder()
    ↓
大模型生成
    ↓
流式返回结果
    ├─ DATA事件 - 文本内容
    ├─ PARAM事件 - 工具参数
    └─ STOP事件 - 结束标记
```

### 4.2 记忆管理流程

```
对话开始
    ↓
生成conversationId = userId_sessionId
    ↓
RedisChatMemory.get(conversationId, 1000)
    ↓
加载历史消息到上下文
    ↓
用户提问 + 历史消息 → 大模型
    ↓
大模型生成回答
    ↓
RedisChatMemory.add(conversationId, messages)
    ↓
存储新消息到Redis
    ↓
RecordOptimizationAdvisor.optimization()
    ↓
优化历史记录 (删除路由转发消息)
```

### 4.3 工具调用流程

```
大模型需要调用工具
    ↓
设置toolContext (userId, requestId)
    ↓
工具方法执行
    ├─ CourseTools.queryCourseById()
    │   └─ CourseClient.baseInfo()
    └─ OrderTools.prePlaceOrder()
        └─ TradeClient.prePlaceOrder()
    ↓
结果存储到ToolResultHolder
    ├─ key: requestId
    └─ field: courseInfo_xxx / prePlaceOrder
    ↓
大模型继续生成
    ↓
生成完成
    ↓
从ToolResultHolder获取结果
    ↓
返回PARAM事件给前端
```

## 5. 技术亮点

### 5.1 多智能体协作

- **智能路由**: RouteAgent根据用户意图自动选择最合适的智能体
- **专业分工**: 每个智能体专注于特定领域,提高回答质量
- **灵活扩展**: 新增智能体只需实现Agent接口并注册为Bean

### 5.2 流式响应

- **实时体验**: 使用SSE(Server-Sent Events)实现流式响应
- **中断支持**: 支持用户随时中断生成并保存历史
- **状态管理**: 使用ConcurrentHashMap管理生成状态

### 5.3 记忆优化

- **智能清理**: 自动删除路由转发消息,保持历史记录简洁
- **Redis存储**: 使用Redis List高效存储和检索历史消息
- **上下文传递**: 通过conversationId关联用户和会话

### 5.4 配置热更新

- **Nacos集成**: 从Nacos配置中心动态加载系统提示词
- **原子引用**: 使用AtomicReference保证线程安全
- **监听器机制**: 配置变更时自动更新,无需重启服务

### 5.5 工具调用

- **函数调用**: 基于Spring AI的Function Calling机制
- **结果传递**: 通过ToolResultHolder传递工具执行结果
- **上下文传递**: 通过ToolContext传递userId和requestId

## 6. 配置说明

### 6.1 application.yml

```yaml
server:
  port: 8094  # 服务端口

spring:
  application:
    name: aigc-service  # 服务名称
  main:
    allow-circular-references: true  # 允许循环引用

tj:
  ai:
    prompt:
      system:
        chat:
          data-id: system-chat-message.txt  # 通用对话提示词
          group: DEFAULT_GROUP
          timeout-ms: 20000
        route-agent:
          data-id: route-agent-system-message.txt  # 路由智能体提示词
        recommend-agent:
          data-id: recommend-agent-system-message.txt  # 推荐智能体提示词
        buy-agent:
          data-id: buy-agent-system-message.txt  # 购买智能体提示词
        consult-agent:
          data-id: consult-agent-system-message.txt  # 咨询智能体提示词
        knowledge-agent:
          data-id: knowledge-agent-system-message.txt  # 知识讲解智能体提示词
        text:
          data-id: text-system-chat-message.txt  # 文本处理提示词
```

### 6.2 Nacos配置

需要在Nacos配置中心创建以下配置文件:

- `system-chat-message.txt`: 通用对话系统提示词
- `route-agent-system-message.txt`: 路由智能体系统提示词
- `recommend-agent-system-message.txt`: 推荐智能体系统提示词
- `buy-agent-system-message.txt`: 购买智能体系统提示词
- `consult-agent-system-message.txt`: 咨询智能体系统提示词
- `knowledge-agent-system-message.txt`: 知识讲解智能体系统提示词
- `text-system-chat-message.txt`: 文本处理系统提示词

## 7. API接口

### 7.1 对话接口

#### 流式对话

```
POST /chat
Content-Type: application/json

{
  "question": "我想学习Java课程",
  "sessionId": "abc123"
}

Response:
Content-Type: text/event-stream

event: message
data: {"eventType":"DATA","eventData":"我为您推荐以下Java课程"}

event: message
data: {"eventType":"PARAM","eventData":{"courseInfo_1":{...}}}

event: message
data: {"eventType":"STOP","eventData":null}
```

#### 停止生成

```
POST /chat/stop?sessionId=abc123
```

#### 文本对话

```
POST /chat/text
Content-Type: application/json

"请帮我润色这段文字"
```

### 7.2 会话接口

#### 创建会话

```
POST /session/create?num=3

Response:
{
  "sessionId": "abc123",
  "examples": [...]
}
```

#### 查询历史消息

```
GET /session/messages?sessionId=abc123

Response:
[
  {
    "content": "我想学习Java课程",
    "type": "USER"
  },
  {
    "content": "我为您推荐以下Java课程",
    "type": "ASSISTANT",
    "params": {...}
  }
]
```

#### 查询历史会话

```
GET /session/history

Response:
{
  "当天": [...],
  "最近30天": [...],
  "最近1年": [...],
  "1年以上": [...]
}
```

## 8. 部署说明

### 8.1 环境要求

- JDK 17+
- Maven 3.6+
- Redis 6.0+
- MySQL 8.0+
- Elasticsearch 8.15.5+
- Nacos 2.x

### 8.2 配置步骤

1. 配置Nacos连接信息
2. 在Nacos中创建系统提示词配置文件
3. 配置Redis连接信息
4. 配置MySQL数据库连接
5. 配置Elasticsearch连接信息
6. 配置DashScope API Key
7. 配置OpenAI API Key (可选)

### 8.3 启动步骤

```bash
# 编译打包
mvn clean package

# 启动服务
java -jar tj-aigc.jar

# 或使用Maven插件启动
mvn spring-boot:run
```

## 9. 监控和日志

### 9.1 日志配置

- 日志文件位置: `logs/aigc-service/spring.log`
- 日志级别: INFO
- 日志格式: 默认Spring Boot格式

### 9.2 监控指标

- 对话请求数
- 对话响应时间
- 智能体调用次数
- 工具调用次数
- Redis连接数
- Elasticsearch查询次数

## 10. 故障排查

### 10.1 常见问题

1. **对话无响应**
   - 检查DashScope API Key是否正确
   - 检查网络连接是否正常
   - 查看日志中的错误信息

2. **历史消息丢失**
   - 检查Redis连接是否正常
   - 检查Redis内存是否充足
   - 检查conversationId是否正确

3. **工具调用失败**
   - 检查Feign客户端配置
   - 检查目标服务是否正常
   - 检查用户ID是否正确传递

4. **配置热更新不生效**
   - 检查Nacos监听器是否正常
   - 检查配置文件格式是否正确
   - 检查dataId和group是否匹配

## 11. 性能优化

### 11.1 缓存策略

- **Redis缓存**: 对话历史消息缓存
- **本地缓存**: 系统提示词缓存
- **向量缓存**: Elasticsearch向量检索缓存

### 11.2 并发控制

- **线程池**: 异步更新会话信息
- **连接池**: Redis连接池配置
- **限流**: 对话请求限流

### 11.3 资源优化

- **消息清理**: 定期清理过期对话历史
- **内存管理**: 控制历史消息数量
- **连接复用**: Feign连接复用

## 12. 安全考虑

### 12.1 认证授权

- 基于tj-auth-resource-sdk的统一认证
- 用户ID从UserContext获取
- API接口权限控制

### 12.2 数据安全

- 敏感信息加密存储
- API Key安全配置
- 用户数据隔离

### 12.3 输入验证

- 用户输入长度限制
- SQL注入防护
- XSS攻击防护

## 13. 扩展指南

### 13.1 新增智能体

1. 创建新的智能体类,继承AbstractAgent
2. 实现getAgentType()方法
3. 实现systemMessage()方法
4. 如需工具调用,实现tools()方法
5. 如需Advisor增强,实现advisors()方法
6. 使用@Component注解注册为Spring Bean
7. 在AgentTypeEnum中添加新的类型枚举
8. 在Nacos中配置对应的系统提示词

### 13.2 新增工具

1. 创建新的工具类
2. 使用@Tool注解标注工具方法
3. 使用@ToolParam注解标注方法参数
4. 实现工具逻辑
5. 将结果存储到ToolResultHolder
6. 使用@Component注解注册为Spring Bean

### 13.3 新增Advisor

1. 实现CallAroundAdvisor或StreamAroundAdvisor接口
2. 实现aroundCall()或aroundStream()方法
3. 在SpringAIConfig中配置Advisor
4. 设置合适的执行顺序

## 14. 测试指南

### 14.1 单元测试

- 智能体单元测试
- 工具类单元测试
- 服务层单元测试

### 14.2 集成测试

- 对话流程集成测试
- 工具调用集成测试
- 记忆管理集成测试

### 14.3 性能测试

- 并发对话性能测试
- 响应时间测试
- 资源占用测试

## 15. 版本历史

| 版本 | 日期 | 说明 |
|------|------|------|
| 1.0.0 | 2024-01-01 | 初始版本 |

## 16. 参考文档

- [Spring AI官方文档](https://docs.spring.io/spring-ai/reference/)
- [阿里云通义千问文档](https://help.aliyun.com/zh/dashscope/)
- [OpenAI API文档](https://platform.openai.com/docs/)
- [Nacos文档](https://nacos.io/docs/)
- [Reactor文档](https://projectreactor.io/docs)

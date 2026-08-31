# tj-aigc模块面试文档

## 目录

1. [架构设计](#1-架构设计)
2. [核心组件](#2-核心组件)
3. [技术实现](#3-技术实现)
4. [性能优化](#4-性能优化)
5. [场景问题](#5-场景问题)
6. [实战案例](#6-实战案例)

---

## 1. 架构设计

### 1.1 初级题目

#### Q1: tj-aigc模块的主要功能是什么？

**参考答案：**

tj-aigc模块是智学在线的AI生成内容服务，主要功能包括：

1. **智能对话**: 支持流式和非流式两种对话模式
2. **多智能体路由**: 根据用户意图自动路由到不同的专业智能体
3. **课程推荐**: 基于用户需求和课程信息进行智能推荐
4. **课程咨询**: 回答用户关于课程的咨询问题
5. **课程购买**: 辅助用户完成课程购买流程
6. **知识讲解**: 提供课程知识的详细讲解
7. **会话管理**: 支持会话创建、历史记录查询、会话分组等功能
8. **记忆管理**: 基于Redis的对话历史记忆功能

**技术栈：**
- Spring Boot 3.x
- Spring AI 1.0.0-M6.1
- 阿里云通义千问 (DashScope)
- OpenAI GPT
- Redis
- MySQL
- Elasticsearch
- Nacos

---

#### Q2: tj-aigc模块采用了什么架构模式？

**参考答案：**

tj-aigc模块采用了多种架构模式：

1. **分层架构**:
   - Controller层：处理HTTP请求
   - Service层：业务逻辑处理
   - Agent层：智能体处理
   - Tools层：工具调用
   - Memory层：记忆管理

2. **微服务架构**:
   - 独立部署的AIGC服务
   - 通过Feign调用其他微服务
   - 使用Nacos进行服务发现和配置管理

3. **事件驱动架构**:
   - 使用SSE (Server-Sent Events) 实现流式响应
   - 基于Reactor的响应式编程

4. **多智能体架构**:
   - 路由智能体负责意图识别
   - 专业智能体负责具体业务处理
   - 智能体之间通过接口解耦

---

#### Q3: 请画出tj-aigc模块的整体架构图。

**参考答案：**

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

---

### 1.2 中级题目

#### Q4: 为什么采用多智能体架构，而不是单一智能体？

**参考答案：**

**单一智能体的问题：**
1. **职责不清**: 一个智能体需要处理所有类型的请求，导致系统提示词过长
2. **性能问题**: 所有请求都经过同一个智能体，无法针对不同场景优化
3. **维护困难**: 修改一个功能可能影响其他功能
4. **扩展性差**: 新增功能需要修改核心逻辑

**多智能体架构的优势：**
1. **职责分离**: 每个智能体专注于特定领域，提示词更精准
2. **性能优化**: 可以针对不同场景选择不同的大模型和参数
3. **易于维护**: 修改一个智能体不影响其他智能体
4. **灵活扩展**: 新增智能体只需实现Agent接口
5. **专业分工**: 
   - RouteAgent: 意图识别
   - RecommendAgent: 课程推荐
   - BuyAgent: 课程购买
   - ConsultAgent: 课程咨询
   - KnowledgeAgent: 知识讲解

**代码示例：**

```java
// 单一智能体（不推荐）
public class GeneralAgent {
    public String process(String question) {
        // 需要处理所有类型的请求
        if (question.contains("推荐")) {
            return recommend(question);
        } else if (question.contains("购买")) {
            return buy(question);
        } else if (question.contains("咨询")) {
            return consult(question);
        }
        // ... 更多判断
    }
}

// 多智能体架构（推荐）
public interface Agent {
    Flux<ChatEventVO> processStream(String question, String sessionId);
    AgentTypeEnum getAgentType();
}

// 路由智能体
@Component
public class RouteAgent extends AbstractAgent {
    @Override
    public AgentTypeEnum getAgentType() {
        return AgentTypeEnum.ROUTE;
    }
}

// 推荐智能体
@Component
public class RecommendAgent extends AbstractAgent {
    @Override
    public AgentTypeEnum getAgentType() {
        return AgentTypeEnum.RECOMMEND;
    }
    
    @Override
    public Object[] tools() {
        return new Object[]{courseTools};
    }
}
```

---

#### Q5: 如何实现智能体的动态路由？

**参考答案：**

**路由流程：**

1. **意图识别**: RouteAgent分析用户问题，识别用户意图
2. **智能体选择**: 根据意图选择对应的专业智能体
3. **请求转发**: 将用户问题转发给专业智能体处理

**实现代码：**

```java
@Service
@RequiredArgsConstructor
public class AgentServiceImpl implements ChatService {
    
    private final ChatClient openAiChatClient;
    private final SystemPromptConfig systemPromptConfig;
    
    @Override
    public Flux<ChatEventVO> chat(String question, String sessionId) {
        // 1. 通过路由智能体分析意图
        Agent routeAgent = this.findAgentByType(AgentTypeEnum.ROUTE);
        String result = routeAgent.process(question, sessionId);
        
        // 2. 解析智能体类型
        AgentTypeEnum agentTypeEnum = AgentTypeEnum.agentNameOf(result);
        
        // 3. 根据枚举类型查询bean
        Agent agent = this.findAgentByType(agentTypeEnum);
        
        if (null == agent) {
            // 找不到对应的智能体，直接返回结果
            ChatEventVO chatEventVO = ChatEventVO.builder()
                    .eventType(ChatEventTypeEnum.DATA.getValue())
                    .eventData(result)
                    .build();
            return Flux.just(chatEventVO, AbstractAgent.STOP_EVENT);
        }
        
        // 4. 调用专业智能体处理
        return agent.processStream(question, sessionId);
    }
    
    private Agent findAgentByType(AgentTypeEnum agentTypeEnum) {
        if (agentTypeEnum == null) {
            return null;
        }
        
        // 从Spring容器中查找对应的bean
        Map<String, Agent> agentMap = SpringUtil.getBeansOfType(Agent.class);
        for (Agent agent : agentMap.values()) {
            if (agent.getAgentType() == agentTypeEnum) {
                return agent;
            }
        }
        return null;
    }
}
```

**路由智能体的系统提示词：**

```
你是一个路由智能体，负责分析用户意图并选择合适的智能体处理请求。

可选的智能体包括:
- RECOMMEND: 课程推荐相关的问题，如"推荐一些Java课程"
- BUY: 课程购买相关的问题，如"我想购买Python课程"
- CONSULT: 课程咨询相关的问题，如"Java课程学什么内容"
- KNOWLEDGE: 知识讲解相关的问题，如"解释一下Java多态"

请根据用户问题，返回最合适的智能体名称(如RECOMMEND)，不要返回其他内容。
```

**优势：**
1. **动态查找**: 通过Spring容器动态查找智能体Bean
2. **易于扩展**: 新增智能体只需实现Agent接口并注册为Bean
3. **类型安全**: 使用枚举类型，避免字符串硬编码

---

#### Q6: 如何保证智能体的线程安全？

**参考答案：**

**线程安全问题：**

1. **状态共享**: 多个请求同时访问同一个智能体实例
2. **并发修改**: 多个线程同时修改共享状态
3. **竞态条件**: 读写操作没有正确的同步

**解决方案：**

1. **无状态设计**: 智能体本身不维护状态，状态存储在外部

```java
// 好的设计（无状态）
@Component
public class RecommendAgent extends AbstractAgent {
    private final SystemPromptConfig systemPromptConfig;
    private final CourseTools courseTools;
    private final VectorStore vectorStore;
    
    // 所有依赖通过构造函数注入，不维护可变状态
    @Override
    public Flux<ChatEventVO> processStream(String question, String sessionId) {
        // 使用局部变量，不共享状态
        var requestId = this.generateRequestId();
        StringBuilder outputBuilder = new StringBuilder();
        // ...
    }
}
```

2. **线程安全的集合**: 使用ConcurrentHashMap等线程安全的集合

```java
// AbstractAgent.java
public abstract class AbstractAgent implements Agent {
    
    // 使用ConcurrentHashMap确保线程安全
    public static final Map<String, Boolean> GENERATE_STATUS = new ConcurrentHashMap<>();
    
    @Override
    public void stop(String sessionId) {
        GENERATE_STATUS.remove(sessionId);
    }
}
```

3. **原子引用**: 使用AtomicReference保证原子性

```java
// SystemPromptConfig.java
private final AtomicReference<String> chatSystemMessage = new AtomicReference<>();

public void receiveConfigInfo(String info) {
    target.set(info);  // 原子操作，线程安全
}
```

4. **不可变对象**: 使用不可变对象避免并发修改

```java
// ChatEventVO使用Builder模式，创建后不可变
@Builder
public class ChatEventVO {
    private final String eventType;
    private final Object eventData;
    
    // 没有setter方法，创建后不可变
}
```

**并发测试：**

```java
@Test
public void testConcurrentAgentAccess() throws InterruptedException {
    Agent agent = new RecommendAgent(...);
    CountDownLatch latch = new CountDownLatch(100);
    
    for (int i = 0; i < 100; i++) {
        new Thread(() -> {
            agent.processStream("test", "session" + ThreadLocalRandom.current().nextInt());
            latch.countDown();
        }).start();
    }
    
    latch.await();
    // 验证没有并发问题
}
```

---

### 1.3 高级题目

#### Q7: 如何设计一个高可用的AIGC系统？

**参考答案：**

**高可用架构设计：**

1. **服务层高可用**:
   - 多实例部署，避免单点故障
   - 使用负载均衡分发请求
   - 健康检查和自动故障转移

2. **数据层高可用**:
   - Redis主从复制，读写分离
   - MySQL主从复制，数据备份
   - Elasticsearch集群部署

3. **AI服务高可用**:
   - 多AI服务提供商（通义千问、OpenAI）
   - 自动故障切换
   - 请求重试和降级

4. **配置中心高可用**:
   - Nacos集群部署
   - 配置热更新
   - 本地配置缓存

**架构图：**

```
                    ┌─────────┐
                    │  Nginx  │
                    │ (LB)    │
                    └────┬────┘
                         │
              ┌──────────┼──────────┐
              │          │          │
         ┌────▼────┐ ┌──▼────┐ ┌──▼────┐
         │ AIGC-1  │ │ AIGC-2 │ │ AIGC-3 │
         └────┬────┘ └──┬────┘ └──┬────┘
              │          │          │
              └──────────┼──────────┘
                         │
              ┌──────────┼──────────┐
              │          │          │
         ┌────▼────┐ ┌──▼────┐ ┌──▼────┐
         │Redis-1  │ │Redis-2 │ │Redis-3 │
         └────┬────┘ └──┬────┘ └──┬────┘
              │          │          │
              └──────────┼──────────┘
                         │
              ┌──────────┼──────────┐
              │          │          │
         ┌────▼────┐ ┌──▼────┐ ┌──▼────┐
         │DashScope │ │ OpenAI │ │本地模型 │
         └─────────┘ └────────┘ └────────┘
```

**实现代码：**

```java
@Configuration
public class HighAvailabilityConfig {
    
    @Bean
    @Primary
    public ChatClient primaryChatClient() {
        // 通义千问作为主要服务
        return ChatClient.builder(dashScopeChatModel).build();
    }
    
    @Bean
    public ChatClient fallbackChatClient() {
        // OpenAI作为备用服务
        return ChatClient.builder(openAiChatModel).build();
    }
}

@Service
public class HighAvailabilityChatService {
    
    private final ChatClient primaryChatClient;
    private final ChatClient fallbackChatClient;
    
    public Flux<ChatEventVO> chatWithFallback(String question, String sessionId) {
        return primaryChatClient.prompt()
                .user(question)
                .stream()
                .chatResponse()
                .onErrorResume(e -> {
                    log.error("Primary service failed, using fallback", e);
                    return fallbackChatClient.prompt()
                            .user(question)
                            .stream()
                            .chatResponse();
                });
    }
}
```

**监控和告警：**

```java
@Component
public class HealthMonitor {
    
    @Scheduled(fixedRate = 30000)
    public void checkHealth() {
        // 检查各个服务的健康状态
        boolean dashScopeHealthy = checkDashScopeHealth();
        boolean openAiHealthy = checkOpenAIHealth();
        boolean redisHealthy = checkRedisHealth();
        
        if (!dashScopeHealthy || !openAiHealthy || !redisHealthy) {
            // 发送告警
            alertService.sendAlert("Service unhealthy");
        }
    }
}
```

---

#### Q8: 如何实现AIGC系统的灰度发布？

**参考答案：**

**灰度发布策略：**

1. **流量控制**: 控制新版本的流量比例
2. **A/B测试**: 对比新旧版本的效果
3. **快速回滚**: 发现问题立即回滚

**实现方案：**

1. **基于用户ID的灰度**:

```java
@Service
public class GrayReleaseService {
    
    private final int GRAY_PERCENTAGE = 10;  // 10%流量到新版本
    
    public boolean shouldUseNewVersion(Long userId) {
        // 基于用户ID的哈希值决定
        int hash = Math.abs(userId.hashCode());
        return hash % 100 < GRAY_PERCENTAGE;
    }
    
    public Agent getAgent(Long userId) {
        if (shouldUseNewVersion(userId)) {
            return newVersionAgent;
        } else {
            return oldVersionAgent;
        }
    }
}
```

2. **基于配置的灰度**:

```java
@Configuration
@ConfigurationProperties(prefix = "gray.release")
public class GrayReleaseConfig {
    private int percentage = 0;
    private List<Long> userIds = new ArrayList<>();
    
    // getters and setters
}

@Service
public class AgentServiceImpl {
    
    private final GrayReleaseConfig grayReleaseConfig;
    
    public Agent getAgent(Long userId) {
        // 白名单用户优先
        if (grayReleaseConfig.getUserIds().contains(userId)) {
            return newVersionAgent;
        }
        
        // 按比例灰度
        if (Math.random() * 100 < grayReleaseConfig.getPercentage()) {
            return newVersionAgent;
        }
        
        return oldVersionAgent;
    }
}
```

3. **基于Nacos配置的动态灰度**:

```yaml
# Nacos配置
gray:
  release:
    percentage: 10
    user-ids:
      - 123
      - 456
      - 789
```

```java
@Component
@RefreshScope  // 支持配置热更新
public class DynamicGrayReleaseService {
    
    @Value("${gray.release.percentage:0}")
    private int percentage;
    
    @Value("${gray.release.user-ids:}")
    private List<Long> userIds;
    
    public boolean shouldUseNewVersion(Long userId) {
        if (userIds.contains(userId)) {
            return true;
        }
        return Math.random() * 100 < percentage;
    }
}
```

**监控和对比：**

```java
@Component
public class GrayReleaseMonitor {
    
    public void monitorMetrics() {
        // 对比新旧版本的关键指标
        Metrics oldVersionMetrics = collectMetrics("old");
        Metrics newVersionMetrics = collectMetrics("new");
        
        // 对比响应时间
        if (newVersionMetrics.getAvgResponseTime() > oldVersionMetrics.getAvgResponseTime() * 1.2) {
            log.warn("New version response time is too slow");
            // 自动回滚
            rollbackToOldVersion();
        }
        
        // 对比错误率
        if (newVersionMetrics.getErrorRate() > oldVersionMetrics.getErrorRate() * 1.5) {
            log.warn("New version error rate is too high");
            // 自动回滚
            rollbackToOldVersion();
        }
    }
}
```

---

## 2. 核心组件

### 2.1 初级题目

#### Q9: SessionId、RequestId、MessageId的区别是什么？

**参考答案：**

| 特性 | SessionId | RequestId | MessageId |
|------|-----------|------------|------------|
| **用途** | 标识整个对话会话 | 标识单次对话请求 | 标识大模型响应 |
| **来源** | 服务端生成 | 服务端生成 | 大模型生成 |
| **生成时机** | 创建会话时 | 每次对话请求时 | 每次大模型响应时 |
| **生命周期** | 会话级别（长期） | 请求级别（短期） | 响应级别（极短） |
| **存储位置** | 数据库 + Redis | ToolResultHolder（内存） | ToolResultHolder（内存） |
| **持久化** | ✅ 持久化 | ❌ 临时 | ❌ 临时 |
| **主要用途** | 管理会话 | 关联工具结果 | 关联响应和工具 |
| **用户可见** | ✅ 前端传递 | ❌ 内部使用 | ❌ 内部使用 |
| **数量关系** | 1个会话 = 1个 | 1个会话 = N个 | 1个请求 = 1个 |

**关系图：**

```
用户会话
  ├─ SessionId: abc123 (会话ID，整个会话固定)
  │
  ├─ 请求1
  │   ├─ RequestId: req_001 (请求ID，单次请求固定)
  │   └─ MessageId: msg_001 (消息ID，大模型返回)
  │
  ├─ 请求2
  │   ├─ RequestId: req_002 (请求ID，单次请求固定)
  │   └─ MessageId: msg_002 (消息ID，大模型返回)
  │
  └─ 请求3
      ├─ RequestId: req_003 (请求ID，单次请求固定)
      └─ MessageId: msg_003 (消息ID，大模型返回)
```

**使用场景：**

```java
// SessionId使用场景
String conversationId = ChatService.getConversationId(sessionId);
List<Message> history = redisChatMemory.get(conversationId, 1000);

// RequestId使用场景
ToolResultHolder.put(requestId, "courseInfo_1", courseInfo);

// MessageId使用场景
var messageId = chatResponse.getMetadata().getId();
ToolResultHolder.put(messageId, Constant.REQUEST_ID, requestId);
```

---

#### Q10: Advisor的作用是什么？

**参考答案：**

**Advisor = 增强器/顾问**

在Spring AI中，Advisor是一种拦截器模式，用于在AI对话请求和响应的过程中增强功能。

**核心作用：**

1. **日志记录**: 记录请求和响应信息
2. **记忆管理**: 自动加载和保存对话历史
3. **记录优化**: 优化对话历史记录
4. **向量检索**: 从向量数据库检索相关文档
5. **认证授权**: 验证用户身份和权限
6. **限流控制**: 控制请求频率
7. **缓存优化**: 缓存AI响应结果

**tj-aigc中的Advisor：**

1. **SimpleLoggerAdvisor**: 日志记录器
2. **MessageChatMemoryAdvisor**: 记忆管理器
3. **RecordOptimizationAdvisor**: 记录优化器
4. **QuestionAnswerAdvisor**: 向量检索器

**执行顺序：**

```
用户请求
  ↓
1. SimpleLoggerAdvisor (记录请求日志)
  ↓
2. MessageChatMemoryAdvisor (加载历史记录)
  ↓
3. RecordOptimizationAdvisor (优化历史记录)
  ↓
4. QuestionAnswerAdvisor (向量检索，如果有)
  ↓
大模型处理
  ↓
5. QuestionAnswerAdvisor (处理向量检索结果)
  ↓
6. RecordOptimizationAdvisor (优化响应记录)
  ↓
7. MessageChatMemoryAdvisor (保存新记录)
  ↓
8. SimpleLoggerAdvisor (记录响应日志)
  ↓
用户接收响应
```

**代码示例：**

```java
// 配置Advisor
@Bean
public ChatClient dashScopeChatClient(ChatClient.Builder dashScopeChatClientBuilder,
                                     Advisor loggerAdvisor,
                                     Advisor messageChatMemoryAdvisor,
                                     Advisor recordOptimizationAdvisor) {
    return dashScopeChatClientBuilder
            .defaultAdvisors(
                loggerAdvisor,
                messageChatMemoryAdvisor,
                recordOptimizationAdvisor
            )
            .build();
}
```

---

#### Q11: RedisChatMemory的作用是什么？

**参考答案：**

**RedisChatMemory = 基于Redis的聊天记忆实现**

**核心功能：**

1. **消息存储**: 将对话消息存储到Redis List中
2. **消息检索**: 根据会话ID检索历史消息
3. **消息清理**: 支持清空指定会话的消息
4. **记录优化**: 提供optimization方法优化对话记录

**存储结构：**

```
Redis Key: "CHAT:{userId}_{sessionId}"
Redis Value: List<Message> (JSON字符串)

示例：
Key: "CHAT:123_abc123"
Value: [
  '{"type":"USER","content":"我想学习Java课程"}',
  '{"type":"ASSISTANT","content":"我为您推荐以下Java课程..."}',
  '{"type":"USER","content":"推荐一些Java课程"}',
  '{"type":"ASSISTANT","content":"以下是推荐..."}'
]
```

**核心方法：**

```java
public class RedisChatMemory implements ChatMemory {
    
    @Override
    public void add(String conversationId, List<Message> messages) {
        String key = this.getKey(conversationId);
        var listOperations = this.stringRedisTemplate.boundListOps(key);
        messages.forEach(message -> listOperations.rightPush(MessageUtil.toJson(message)));
    }
    
    @Override
    public List<Message> get(String conversationId, int lastN) {
        String key = this.getKey(conversationId);
        var listOperations = this.stringRedisTemplate.boundListOps(key);
        var messages = listOperations.range(0, lastN);
        return CollStreamUtil.toList(messages, MessageUtil::toMessage);
    }
    
    @Override
    public void clear(String conversationId) {
        this.stringRedisTemplate.delete(this.getKey(conversationId));
    }
    
    public void optimization(String conversationId) {
        var redisKey = this.getKey(conversationId);
        var listOps = this.stringRedisTemplate.boundListOps(redisKey);
        listOps.rightPop(2);
    }
}
```

**使用场景：**

```java
// 1. 对话开始时加载历史
String conversationId = ChatService.getConversationId(sessionId);
List<Message> history = redisChatMemory.get(conversationId, 1000);

// 2. 将历史记录注入到大模型上下文
ChatClient.prompt()
    .advisors(advisor -> advisor
        .param(CHAT_MEMORY_CONVERSATION_ID_KEY, conversationId))
    .user(question);

// 3. 对话结束后保存新消息
redisChatMemory.add(conversationId, newMessages);

// 4. 优化历史记录（删除路由转发消息）
redisChatMemory.optimization(conversationId);
```

---

### 2.2 中级题目

#### Q12: 如何实现工具调用（Function Calling）？

**参考答案：**

**工具调用流程：**

1. **大模型决定调用工具**: 分析用户问题，判断需要调用哪个工具
2. **执行工具方法**: 调用对应的工具方法
3. **获取工具结果**: 工具执行后返回结果
4. **继续生成**: 大模型基于工具结果继续生成回答
5. **返回结果**: 将工具结果返回给前端

**实现步骤：**

1. **定义工具类**:

```java
@Component
@RequiredArgsConstructor
public class CourseTools {
    
    private final CourseClient courseClient;
    
    @Tool(description = "根据课程ID查询课程详细信息")
    public CourseInfo queryCourseById(@ToolParam(description = "课程ID") Long courseId,
                                  ToolContext toolContext) {
        return Optional.ofNullable(courseId)
                .map(id -> CourseInfo.of(this.courseClient.baseInfo(courseId, true)))
                .map(courseInfo -> {
                    // 存储工具结果
                    String key = Convert.toStr(toolContext.getContext().get(Constant.REQUEST_ID));
                    String field = "courseInfo_" + courseId;
                    ToolResultHolder.put(key, field, courseInfo);
                    return courseInfo;
                })
                .orElse(null);
    }
}
```

2. **注册工具**:

```java
@Component
@RequiredArgsConstructor
public class RecommendAgent extends AbstractAgent {
    
    private final CourseTools courseTools;
    
    @Override
    public Object[] tools() {
        return new Object[]{courseTools};
    }
}
```

3. **传递工具上下文**:

```java
@Override
public Map<String, Object> toolContext(String sessionId, String requestId) {
    var userId = UserContext.getUser();
    return MapUtil.<String, Object>builder()
            .put(Constant.USER_ID, userId)
            .put(Constant.REQUEST_ID, requestId)
            .build();
}
```

4. **关联工具结果**:

```java
.map(chatResponse -> {
    var finishReason = chatResponse.getResult().getMetadata().getFinishReason();
    if (StrUtil.equals(Constant.STOP, finishReason)) {
        var messageId = chatResponse.getMetadata().getId();
        ToolResultHolder.put(messageId, Constant.REQUEST_ID, requestId);
    }
    // ...
})
```

5. **返回工具结果**:

```java
.concatWith(Flux.defer(() -> {
    var map = ToolResultHolder.get(requestId);
    if (CollUtil.isNotEmpty(map)) {
        ToolResultHolder.remove(requestId);
        ChatEventVO chatEventVO = ChatEventVO.builder()
                .eventData(map)
                .eventType(ChatEventTypeEnum.PARAM.getValue())
                .build();
        return Flux.just(chatEventVO, STOP_EVENT);
    }
    return Flux.just(STOP_EVENT);
}))
```

**工具调用示例：**

```
用户问题: "推荐Java课程"

大模型分析: 需要调用工具查询Java课程

工具调用: CourseTools.queryCourseById(1, toolContext)

工具执行: 
  - 调用CourseClient.baseInfo(1)
  - 获取课程信息: Java基础课程
  - 存储结果: ToolResultHolder["req_001"]["courseInfo_1"] = {...}

大模型继续: 基于工具结果生成推荐内容

返回结果: 
  - DATA事件: "我为您推荐以下Java课程..."
  - PARAM事件: {"courseInfo_1": {...}}
  - STOP事件: null
```

---

#### Q13: 如何实现流式响应？

**参考答案：**

**流式响应原理：**

使用SSE (Server-Sent Events) 技术，服务端将响应分块推送给前端，前端实时接收并显示。

**实现步骤：**

1. **控制器返回Flux**:

```java
@RestController
@RequestMapping("/chat")
@RequiredArgsConstructor
public class ChatController {
    
    private final ChatService chatService;
    
    @NoWrapper
    @PostMapping(produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<ChatEventVO> chat(@RequestBody ChatDTO chatDTO) {
        return this.chatService.chat(chatDTO.getQuestion(), chatDTO.getSessionId());
    }
}
```

2. **服务层生成Flux**:

```java
@Override
public Flux<ChatEventVO> processStream(String question, String sessionId) {
    var userId = UserContext.getUser();
    var requestId = this.generateRequestId();
    StringBuilder outputBuilder = new StringBuilder();
    
    return this.getChatClientRequest(sessionId, requestId, question)
            .stream()
            .chatResponse()
            .doFirst(() -> {
                GENERATE_STATUS.put(sessionId, true);
            })
            .doOnComplete(() -> {
                GENERATE_STATUS.remove(sessionId);
            })
            .doOnError(throwable -> GENERATE_STATUS.remove(sessionId))
            .doOnCancel(() -> {
                this.saveStopHistoryRecord(sessionId, outputBuilder.toString());
            })
            .takeWhile(s -> GENERATE_STATUS.getOrDefault(sessionId, false))
            .map(chatResponse -> {
                String text = chatResponse.getResult().getOutput().getText();
                outputBuilder.append(text);
                return ChatEventVO.builder()
                        .eventData(text)
                        .eventType(ChatEventTypeEnum.DATA.getValue())
                        .build();
            })
            .concatWith(Flux.defer(() -> {
                var map = ToolResultHolder.get(requestId);
                if (CollUtil.isNotEmpty(map)) {
                    ToolResultHolder.remove(requestId);
                    ChatEventVO chatEventVO = ChatEventVO.builder()
                            .eventData(map)
                            .eventType(ChatEventTypeEnum.PARAM.getValue())
                            .build();
                    return Flux.just(chatEventVO, STOP_EVENT);
                }
                return Flux.just(STOP_EVENT);
            }));
}
```

3. **前端接收流**:

```javascript
// 前端代码示例
const eventSource = new EventSource('/chat');

eventSource.onmessage = function(event) {
    const data = JSON.parse(event.data);
    
    if (data.eventType === 'DATA') {
        // 显示文本内容
        appendToChat(data.eventData);
    } else if (data.eventType === 'PARAM') {
        // 显示工具参数
        displayToolResult(data.eventData);
    } else if (data.eventType === 'STOP') {
        // 对话结束
        eventSource.close();
    }
};

eventSource.onerror = function(error) {
    console.error('SSE error:', error);
    eventSource.close();
};
```

**流式响应的优势：**

1. **实时体验**: 用户可以实时看到AI的生成过程
2. **降低延迟**: 不需要等待全部生成完成
3. **支持中断**: 用户可以随时停止生成
4. **节省资源**: 不需要缓存完整响应

**中断实现：**

```java
@PostMapping("/stop")
public void stop(@RequestParam("sessionId") String sessionId) {
    this.chatService.stop(sessionId);
}

@Override
public void stop(String sessionId) {
    GENERATE_STATUS.remove(sessionId);
}
```

---

#### Q14: 如何实现配置热更新？

**参考答案：**

**配置热更新原理：**

通过Nacos配置中心的监听器机制，当配置变更时自动更新内存中的配置，无需重启服务。

**实现步骤：**

1. **定义配置类**:

```java
@Data
@Configuration
@ConfigurationProperties(prefix = "tj.ai.prompt")
public class AIProperties {
    
    private System system;
    
    @Data
    public static class System {
        private Chat chat;
        private Chat routeAgent;
        private Chat recommendAgent;
        private Chat buyAgent;
        private Chat consultAgent;
        private Chat knowledgeAgent;
        private Chat text;
        
        @Data
        public static class Chat {
            private String dataId;
            private String group = "DEFAULT_GROUP";
            private long timeoutMs = 20000L;
        }
    }
}
```

2. **配置加载和监听**:

```java
@Slf4j
@Getter
@Configuration
@RequiredArgsConstructor
public class SystemPromptConfig {
    
    private final NacosConfigManager nacosConfigManager;
    private final AIProperties aiProperties;
    
    private final AtomicReference<String> chatSystemMessage = new AtomicReference<>();
    private final AtomicReference<String> routeAgentSystemMessage = new AtomicReference<>();
    private final AtomicReference<String> recommendAgentSystemMessage = new AtomicReference<>();
    
    @PostConstruct
    public void init() {
        loadConfig(aiProperties.getSystem().getChat(), chatSystemMessage);
        loadConfig(aiProperties.getSystem().getRouteAgent(), routeAgentSystemMessage);
        loadConfig(aiProperties.getSystem().getRecommendAgent(), recommendAgentSystemMessage);
    }
    
    private void loadConfig(AIProperties.System.Chat chatConfig, AtomicReference<String> target) {
        try {
            String dataId = chatConfig.getDataId();
            String group = chatConfig.getGroup();
            long timeoutMs = chatConfig.getTimeoutMs();
            
            String config = nacosConfigManager.getConfigService().getConfig(dataId, group, timeoutMs);
            target.set(config);
            log.info("读取{}成功，内容为：{}", target, config);
            
            nacosConfigManager.getConfigService().addListener(dataId, group, new Listener() {
                @Override
                public Executor getExecutor() {
                    return null;
                }
                
                @Override
                public void receiveConfigInfo(String info) {
                    target.set(info);
                    log.info("更新{}成功，内容为：{}", target, info);
                }
            });
        } catch (Exception e) {
            log.error("加载配置失败", e);
        }
    }
}
```

3. **使用原子引用**:

```java
private final AtomicReference<String> chatSystemMessage = new AtomicReference<>();

public String getChatSystemMessage() {
    return chatSystemMessage.get();
}
```

**为什么使用AtomicReference？**

1. **线程安全**: 保证多线程环境下读取和更新的原子性
2. **无锁并发**: 相比synchronized，性能更高
3. **内存可见性**: 保证修改对其他线程立即可见

**Nacos配置示例：**

```
Data ID: system-chat-message.txt
Group: DEFAULT_GROUP

配置内容:
你是一个课程推荐助手，负责为用户推荐合适的课程。

当前时间: {now}

请根据用户的需求，推荐相关的课程，并说明推荐理由。
```

**配置更新流程：**

```
1. 管理员在Nacos控制台修改配置
2. Nacos推送配置变更通知
3. Listener.receiveConfigInfo() 接收新配置
4. AtomicReference.set() 更新内存配置
5. 下次请求使用新配置
```

---

### 2.3 高级题目

#### Q15: 如何实现RAG（检索增强生成）？

**参考答案：**

**RAG原理：**

RAG (Retrieval-Augmented Generation) 是一种结合检索和生成的技术，通过从向量数据库检索相关文档，将检索结果作为上下文注入到大模型，提高回答的准确性。

**实现步骤：**

1. **文档向量化**:

```java
@Service
public class DocumentEmbeddingService {
    
    private final EmbeddingModel embeddingModel;
    private final VectorStore vectorStore;
    
    public void embedAndStoreDocuments(List<Document> documents) {
        documents.forEach(document -> {
            // 生成向量
            List<Double> embedding = embeddingModel.embed(document.getText());
            
            // 存储到向量数据库
            vectorStore.add(List.of(document));
        });
    }
}
```

2. **向量检索**:

```java
@Component
@RequiredArgsConstructor
public class RecommendAgent extends AbstractAgent {
    
    private final VectorStore vectorStore;
    
    @Override
    public List<Advisor> advisors() {
        SearchRequest searchRequest = SearchRequest.builder()
                .query("")
                .topK(999)
                .build();
        return List.of(new QuestionAnswerAdvisor(vectorStore, searchRequest));
    }
}
```

3. **上下文注入**:

```java
// QuestionAnswerAdvisor会自动将检索结果注入到大模型上下文
// 大模型会基于检索结果生成回答
```

**RAG流程：**

```
用户问题: "Java课程推荐"

1. 问题向量化
   ↓
2. 向量检索
   在Elasticsearch中搜索相关文档
   检索结果:
   - Java基础课程介绍
   - Java进阶课程介绍
   - Java就业前景分析
   ↓
3. 上下文注入
   将检索结果作为上下文传递给大模型
   ↓
4. 大模型生成
   基于检索结果生成推荐内容
   ↓
5. 返回结果
   "根据您的需求，我推荐以下Java课程..."
```

**优化策略：**

1. **混合检索**: 结合向量检索和关键词检索
2. **重排序**: 对检索结果进行重新排序
3. **上下文压缩**: 压缩检索结果，减少token消耗

---

#### Q16: 如何实现对话历史的智能优化？

**参考答案：**

**对话历史优化策略：**

1. **删除冗余消息**: 删除路由转发消息
2. **消息摘要**: 对长对话进行摘要
3. **滑动窗口**: 只保留最近N条消息
4. **重要性过滤**: 过滤掉不重要的消息

**实现代码：**

1. **删除路由转发消息**:

```java
public class RecordOptimizationAdvisor implements CallAroundAdvisor {
    
    private final RedisChatMemory redisChatMemory;
    
    @Override
    public AdvisedResponse aroundCall(AdvisedRequest advisedRequest, CallAroundAdvisorChain chain) {
        AdvisedResponse advisedResponse = chain.nextAroundCall(advisedRequest);
        ChatResponse response = advisedResponse.response();
        
        String text = response.getResult().getOutput().getText();
        AgentTypeEnum agentTypeEnum = AgentTypeEnum.agentNameOf(text);
        
        if (null != agentTypeEnum) {
            String key = AbstractChatMemoryAdvisor.CHAT_MEMORY_CONVERSATION_ID_KEY;
            String conversationId = Convert.toStr(advisedResponse.adviseContext().get(key));
            this.redisChatMemory.optimization(conversationId);
        }
        
        return advisedResponse;
    }
}
```

2. **消息摘要**:

```java
@Service
public class MessageSummarizationService {
    
    private final ChatClient chatClient;
    
    public String summarizeMessages(List<Message> messages) {
        if (messages.size() <= 10) {
            return null;  // 消息不多，不需要摘要
        }
        
        // 对前N条消息进行摘要
        List<Message> oldMessages = messages.subList(0, messages.size() - 10);
        String summary = chatClient.prompt()
                .system("请对以下对话历史进行摘要，保留关键信息")
                .user(oldMessages.toString())
                .call()
                .content();
        
        return summary;
    }
}
```

3. **滑动窗口**:

```java
public class SlidingWindowMemory implements ChatMemory {
    
    private final int windowSize = 20;
    private final ChatMemory delegate;
    
    @Override
    public List<Message> get(String conversationId, int lastN) {
        List<Message> messages = delegate.get(conversationId, lastN);
        
        // 只保留最近N条消息
        if (messages.size() > windowSize) {
            return messages.subList(messages.size() - windowSize, messages.size());
        }
        
        return messages;
    }
}
```

**优化效果：**

```
优化前:
[
  {type: "USER", content: "我想学习Java课程"},
  {type: "ASSISTANT", content: "RECOMMEND"},  // 冗余
  {type: "USER", content: "我想学习Java课程"},  // 冗余
  {type: "ASSISTANT", content: "我为您推荐以下Java课程..."},
  {type: "USER", content: "推荐一些Java课程"},
  {type: "ASSISTANT", content: "以下是推荐..."}
]

优化后:
[
  {type: "USER", content: "我想学习Java课程"},
  {type: "ASSISTANT", content: "我为您推荐以下Java课程..."},
  {type: "USER", content: "推荐一些Java课程"},
  {type: "ASSISTANT", content: "以下是推荐..."}
]
```

---

## 3. 技术实现

### 3.1 初级题目

#### Q17: 如何使用Spring AI调用大模型？

**参考答案：**

**基本使用步骤：**

1. **引入依赖**:

```xml
<dependency>
    <groupId>org.springframework.ai</groupId>
    <artifactId>spring-ai-openai-spring-boot-starter</artifactId>
</dependency>

<dependency>
    <groupId>com.alibaba.cloud.ai</groupId>
    <artifactId>spring-ai-alibaba-starter</artifactId>
    <version>1.0.0-M6.1</version>
</dependency>
```

2. **配置大模型**:

```yaml
spring:
  ai:
    openai:
      api-key: ${OPENAI_API_KEY}
      chat:
        options:
          model: gpt-4
          temperature: 0.7
    alibaba:
      api-key: ${DASHSCOPE_API_KEY}
      chat:
        options:
          model: qwen-turbo
          temperature: 0.7
```

3. **创建ChatClient**:

```java
@Configuration
public class SpringAIConfig {
    
    @Bean
    public ChatClient openAiChatClient(ChatClient.Builder openAiChatClientBuilder) {
        return openAiChatClientBuilder.build();
    }
    
    @Bean
    public ChatClient dashScopeChatClient(ChatClient.Builder dashScopeChatClientBuilder) {
        return dashScopeChatClientBuilder.build();
    }
}
```

4. **调用大模型**:

```java
@Service
@RequiredArgsConstructor
public class ChatService {
    
    private final ChatClient dashScopeChatClient;
    
    public String chat(String question) {
        return dashScopeChatClient.prompt()
                .system("你是一个课程推荐助手")
                .user(question)
                .call()
                .content();
    }
    
    public Flux<String> chatStream(String question) {
        return dashScopeChatClient.prompt()
                .system("你是一个课程推荐助手")
                .user(question)
                .stream()
                .content();
    }
}
```

**高级用法：**

1. **添加Advisor**:

```java
@Bean
public ChatClient chatClientWithAdvisors(ChatClient.Builder builder,
                                      Advisor loggerAdvisor,
                                      Advisor memoryAdvisor) {
    return builder
            .defaultAdvisors(loggerAdvisor, memoryAdvisor)
            .build();
}
```

2. **调用工具**:

```java
@Bean
public ChatClient chatClientWithTools(ChatClient.Builder builder,
                                   CourseTools courseTools) {
    return builder
            .defaultTools(courseTools)
            .build();
}
```

3. **自定义参数**:

```java
public String chatWithParams(String question) {
    return chatClient.prompt()
            .system(prompt -> prompt
                    .text("当前时间: {now}")
                    .param("now", LocalDateTime.now()))
            .user(question)
            .call()
            .content();
}
```

---

#### Q18: 如何使用Redis存储对话历史？

**参考答案：**

**Redis存储方案：**

1. **数据结构选择**:

```java
// 使用Redis List存储消息
// Key: "CHAT:{userId}_{sessionId}"
// Value: List<Message> (JSON字符串)
```

2. **实现ChatMemory接口**:

```java
public class RedisChatMemory implements ChatMemory {
    
    @Resource
    private StringRedisTemplate stringRedisTemplate;
    
    public static final String DEFAULT_PREFIX = "CHAT:";
    
    @Override
    public void add(String conversationId, List<Message> messages) {
        if (CollUtil.isEmpty(messages)) {
            return;
        }
        String key = this.getKey(conversationId);
        var listOperations = this.stringRedisTemplate.boundListOps(key);
        messages.forEach(message -> listOperations.rightPush(MessageUtil.toJson(message)));
    }
    
    @Override
    public List<Message> get(String conversationId, int lastN) {
        if (lastN < 0) {
            return List.of();
        }
        String key = this.getKey(conversationId);
        var listOperations = this.stringRedisTemplate.boundListOps(key);
        var messages = listOperations.range(0, lastN);
        return CollStreamUtil.toList(messages, MessageUtil::toMessage);
    }
    
    @Override
    public void clear(String conversationId) {
        this.stringRedisTemplate.delete(this.getKey(conversationId));
    }
    
    private String getKey(String conversationId) {
        return DEFAULT_PREFIX + conversationId;
    }
}
```

3. **消息序列化**:

```java
public class MessageUtil {
    
    public static String toJson(Message message) {
        // 序列化为JSON字符串
        return JSONUtil.toJsonStr(message);
    }
    
    public static Message toMessage(String json) {
        // 反序列化为Message对象
        JSONObject jsonObject = JSONUtil.parseObj(json);
        
        String type = jsonObject.getStr("type");
        String content = jsonObject.getStr("content");
        
        if ("ASSISTANT".equals(type)) {
            return new AssistantMessage(content);
        } else if ("USER".equals(type)) {
            return new UserMessage(content);
        }
        
        return null;
    }
}
```

4. **使用示例**:

```java
@Service
@RequiredArgsConstructor
public class ChatService {
    
    private final ChatMemory chatMemory;
    
    public String chat(String question, String sessionId) {
        String conversationId = ChatService.getConversationId(sessionId);
        
        // 加载历史消息
        List<Message> history = chatMemory.get(conversationId, 1000);
        
        // 调用大模型
        String response = chatClient.prompt()
                .messages(history)
                .user(question)
                .call()
                .content();
        
        // 保存新消息
        List<Message> newMessages = Arrays.asList(
            new UserMessage(question),
            new AssistantMessage(response)
        );
        chatMemory.add(conversationId, newMessages);
        
        return response;
    }
}
```

**优化策略：**

1. **设置过期时间**:

```java
public void add(String conversationId, List<Message> messages) {
    String key = this.getKey(conversationId);
    var listOperations = this.stringRedisTemplate.boundListOps(key);
    messages.forEach(message -> listOperations.rightPush(MessageUtil.toJson(message)));
    
    // 设置过期时间：7天
    listOperations.expire(7, TimeUnit.DAYS);
}
```

2. **限制消息数量**:

```java
public void add(String conversationId, List<Message> messages) {
    String key = this.getKey(conversationId);
    var listOperations = this.stringRedisTemplate.boundListOps(key);
    
    // 只保留最近1000条消息
    Long size = listOperations.size();
    if (size + messages.size() > 1000) {
        listOperations.trim(size + messages.size() - 1000, size + messages.size());
    }
    
    messages.forEach(message -> listOperations.rightPush(MessageUtil.toJson(message)));
}
```

---

### 3.2 中级题目

#### Q19: 如何实现Feign调用时的用户身份传递？

**参考答案：**

**问题场景：**

在AIGC服务中调用其他微服务（如课程服务、订单服务）时，需要传递用户身份信息，否则会返回401未授权错误。

**解决方案：**

1. **使用UserContext传递用户ID**:

```java
@Component
@RequiredArgsConstructor
public class OrderTools {
    
    private final TradeClient tradeClient;
    
    @Tool(description = "预下单")
    public PrePlaceOrder prePlaceOrder(@ToolParam(description = "课程ID列表") List<Number> ids,
                                       ToolContext toolContext) {
        // 从ToolContext中获取userId
        Long userId = Convert.toLong(toolContext.getContext().get(Constant.USER_ID));
        
        // 设置用户ID到UserContext
        UserContext.setUser(userId);
        
        // 调用Feign客户端
        var orderConfirmVO = this.tradeClient.prePlaceOrder(CollStreamUtil.toList(ids, Number::longValue));
        
        return Optional.ofNullable(orderConfirmVO)
                .map(PrePlaceOrder::of)
                .orElse(null);
    }
}
```

2. **配置Feign拦截器**:

```java
@Configuration
public class FeignConfig {
    
    @Bean
    public RequestInterceptor requestInterceptor() {
        return new RequestInterceptor() {
            @Override
            public void apply(RequestTemplate template) {
                // 从UserContext获取用户信息
                Long userId = UserContext.getUser();
                String token = UserContext.getToken();
                
                // 添加到请求头
                template.header("user-info", userId.toString());
                template.header("Authorization", "Bearer " + token);
            }
        };
    }
}
```

3. **实现UserContext**:

```java
public class UserContext {
    
    private static final ThreadLocal<Long> USER_ID = new ThreadLocal<>();
    private static final ThreadLocal<String> TOKEN = new ThreadLocal<>();
    
    public static void setUser(Long userId) {
        USER_ID.set(userId);
    }
    
    public static Long getUser() {
        return USER_ID.get();
    }
    
    public static void setToken(String token) {
        TOKEN.set(token);
    }
    
    public static String getToken() {
        return TOKEN.get();
    }
    
    public static void clear() {
        USER_ID.remove();
        TOKEN.remove();
    }
}
```

4. **配置Feign客户端**:

```java
@FeignClient(name = "trade-service", configuration = FeignConfig.class)
public interface TradeClient {
    
    @PostMapping("/orders/pre-place")
    OrderConfirmVO prePlaceOrder(@RequestBody List<Long> courseIds);
}
```

**完整流程：**

```
1. 用户发起请求
   ↓
2. AIGC服务接收请求，从JWT中解析userId
   ↓
3. 设置UserContext.setUser(userId)
   ↓
4. 调用工具
   ↓
5. 工具从ToolContext获取userId
   ↓
6. 设置UserContext.setUser(userId)
   ↓
7. 调用Feign客户端
   ↓
8. Feign拦截器从UserContext获取userId和token
   ↓
9. 添加到请求头
   ↓
10. 调用目标服务
   ↓
11. 目标服务验证用户身份
   ↓
12. 返回结果
```

**注意事项：**

1. **线程隔离**: 使用ThreadLocal保证线程隔离
2. **及时清理**: 请求结束后清理ThreadLocal，避免内存泄漏
3. **异常处理**: 处理Feign调用异常，避免影响主流程

---

#### Q20: 如何实现SSE流式响应？

**参考答案：**

**SSE (Server-Sent Events) 实现：**

1. **控制器返回Flux**:

```java
@RestController
@RequestMapping("/chat")
@RequiredArgsConstructor
public class ChatController {
    
    private final ChatService chatService;
    
    @NoWrapper
    @PostMapping(produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<ChatEventVO> chat(@RequestBody ChatDTO chatDTO) {
        return this.chatService.chat(chatDTO.getQuestion(), chatDTO.getSessionId());
    }
}
```

2. **服务层生成Flux**:

```java
@Override
public Flux<ChatEventVO> processStream(String question, String sessionId) {
    var requestId = this.generateRequestId();
    StringBuilder outputBuilder = new StringBuilder();
    
    return this.getChatClientRequest(sessionId, requestId, question)
            .stream()
            .chatResponse()
            .map(chatResponse -> {
                String text = chatResponse.getResult().getOutput().getText();
                outputBuilder.append(text);
                return ChatEventVO.builder()
                        .eventData(text)
                        .eventType(ChatEventTypeEnum.DATA.getValue())
                        .build();
            })
            .concatWith(Flux.just(
                ChatEventVO.builder()
                        .eventData(toolResults)
                        .eventType(ChatEventTypeEnum.PARAM.getValue())
                        .build(),
                ChatEventVO.builder()
                        .eventType(ChatEventTypeEnum.STOP.getValue())
                        .build()
            ));
}
```

3. **前端接收SSE**:

```javascript
// 创建EventSource连接
const eventSource = new EventSource('/chat', {
    method: 'POST',
    headers: {
        'Content-Type': 'application/json'
    },
    body: JSON.stringify({
        question: '推荐Java课程',
        sessionId: 'abc123'
    })
});

// 监听消息
eventSource.onmessage = function(event) {
    const data = JSON.parse(event.data);
    
    switch (data.eventType) {
        case 'DATA':
            // 显示文本内容
            appendToChat(data.eventData);
            break;
        case 'PARAM':
            // 显示工具参数
            displayToolResult(data.eventData);
            break;
        case 'STOP':
            // 对话结束
            eventSource.close();
            break;
    }
};

// 监听错误
eventSource.onerror = function(error) {
    console.error('SSE error:', error);
    eventSource.close();
};

// 监听连接打开
eventSource.onopen = function() {
    console.log('SSE connection opened');
};

// 监听连接关闭
eventSource.onclose = function() {
    console.log('SSE connection closed');
};
```

4. **SSE事件格式**:

```java
@Data
@Builder
public class ChatEventVO {
    private String eventType;  // DATA, PARAM, STOP
    private Object eventData;  // 文本内容或工具参数
}
```

**SSE vs WebSocket vs 轮询：**

| 特性 | SSE | WebSocket | 轮询 |
|------|-----|-----------|-------|
| **方向** | 服务端→客户端 | 双向 | 客户端→服务端 |
| **协议** | HTTP | WebSocket | HTTP |
| **实时性** | 高 | 高 | 低 |
| **复杂度** | 低 | 中 | 低 |
| **浏览器支持** | 好 | 好 | 好 |
| **适用场景** | 流式响应 | 实时双向通信 | 简单轮询 |

**优化策略：**

1. **心跳检测**:

```java
@Scheduled(fixedRate = 30000)
public void heartbeat() {
    // 定期发送心跳，保持连接
    Flux.just(ChatEventVO.builder()
            .eventType("HEARTBEAT")
            .build())
            .subscribe();
}
```

2. **超时处理**:

```java
.timeout(Duration.ofMinutes(5))
.onErrorResume(TimeoutException.class, e -> {
    log.error("Request timeout", e);
    return Flux.just(ChatEventVO.builder()
            .eventType("TIMEOUT")
            .eventData("请求超时")
            .build());
})
```

---

### 3.3 高级题目

#### Q21: 如何实现多租户的对话隔离？

**参考答案：**

**多租户隔离策略：**

1. **数据隔离**: 不同租户的数据完全隔离
2. **资源隔离**: 不同租户使用独立的资源
3. **配置隔离**: 不同租户使用不同的配置

**实现方案：**

1. **租户上下文**:

```java
public class TenantContext {
    
    private static final ThreadLocal<Long> TENANT_ID = new ThreadLocal<>();
    
    public static void setTenantId(Long tenantId) {
        TENANT_ID.set(tenantId);
    }
    
    public static Long getTenantId() {
        return TENANT_ID.get();
    }
    
    public static void clear() {
        TENANT_ID.remove();
    }
}
```

2. **租户拦截器**:

```java
@Component
public class TenantInterceptor implements HandlerInterceptor {
    
    @Override
    public boolean preHandle(HttpServletRequest request, 
                           HttpServletResponse response, 
                           Object handler) {
        // 从请求头或JWT中获取租户ID
        String tenantIdStr = request.getHeader("X-Tenant-Id");
        if (StrUtil.isNotBlank(tenantIdStr)) {
            TenantContext.setTenantId(Long.parseLong(tenantIdStr));
        }
        return true;
    }
    
    @Override
    public void afterCompletion(HttpServletRequest request, 
                                  HttpServletResponse response, 
                                  Object handler, 
                                  Exception ex) {
        TenantContext.clear();
    }
}
```

3. **租户隔离的Redis Key**:

```java
public class TenantRedisChatMemory implements ChatMemory {
    
    @Override
    public void add(String conversationId, List<Message> messages) {
        Long tenantId = TenantContext.getTenantId();
        String key = this.getKey(tenantId, conversationId);
        var listOperations = this.stringRedisTemplate.boundListOps(key);
        messages.forEach(message -> listOperations.rightPush(MessageUtil.toJson(message)));
    }
    
    @Override
    public List<Message> get(String conversationId, int lastN) {
        Long tenantId = TenantContext.getTenantId();
        String key = this.getKey(tenantId, conversationId);
        var listOperations = this.stringRedisTemplate.boundListOps(key);
        var messages = listOperations.range(0, lastN);
        return CollStreamUtil.toList(messages, MessageUtil::toMessage);
    }
    
    private String getKey(Long tenantId, String conversationId) {
        return "CHAT:" + tenantId + ":" + conversationId;
    }
}
```

4. **租户隔离的数据库**:

```java
@Data
@TableName("chat_session")
public class ChatSession {
    
    @TableId(type = IdType.AUTO)
    private Long id;
    
    private String sessionId;
    
    private Long userId;
    
    private Long tenantId;  // 租户ID
    
    private String title;
    
    private LocalDateTime updateTime;
}

// 查询时自动过滤租户
public List<ChatSession> queryByTenant(Long tenantId) {
    return lambdaQuery()
            .eq(ChatSession::getTenantId, tenantId)
            .list();
}
```

**租户隔离效果：**

```
租户1:
  Redis Key: "CHAT:1:123_abc123"
  Database: WHERE tenant_id = 1

租户2:
  Redis Key: "CHAT:2:456_def456"
  Database: WHERE tenant_id = 2

租户3:
  Redis Key: "CHAT:3:789_ghi789"
  Database: WHERE tenant_id = 3
```

---

#### Q22: 如何实现AI服务的降级和熔断？

**参考答案：**

**降级和熔断策略：**

1. **降级**: 当AI服务不可用时，使用备用方案
2. **熔断**: 当错误率过高时，暂时停止调用
3. **限流**: 控制请求频率，避免过载

**实现方案：**

1. **使用Resilience4j**:

```java
@Configuration
public class ResilienceConfig {
    
    @Bean
    public CircuitBreaker circuitBreaker() {
        return CircuitBreaker.custom()
                .failureRateThreshold(50)  // 失败率超过50%时熔断
                .waitDurationInOpenState(Duration.ofSeconds(30))  // 熔断30秒
                .slidingWindowSize(10)  // 滑动窗口大小
                .build();
    }
    
    @Bean
    public Retry retry() {
        return Retry.custom()
                .maxAttempts(3)  // 最多重试3次
                .waitDuration(Duration.ofMillis(500))  // 重试间隔500ms
                .retryExceptions(IOException.class, TimeoutException.class)  // 对这些异常重试
                .build();
    }
}
```

2. **降级服务**:

```java
@Service
@RequiredArgsConstructor
public class FallbackChatService {
    
    private final ChatClient fallbackChatClient;
    
    public Flux<ChatEventVO> chatWithFallback(String question, String sessionId) {
        return primaryChatClient.prompt()
                .user(question)
                .stream()
                .chatResponse()
                .onErrorResume(e -> {
                    log.error("Primary service failed, using fallback", e);
                    // 使用备用服务
                    return fallbackChatClient.prompt()
                            .user(question)
                            .stream()
                            .chatResponse();
                });
    }
}
```

3. **熔断器使用**:

```java
@Service
@RequiredArgsConstructor
public class ChatService {
    
    private final CircuitBreaker circuitBreaker;
    private final ChatClient primaryChatClient;
    private final ChatClient fallbackChatClient;
    
    public Flux<ChatEventVO> chat(String question, String sessionId) {
        Supplier<Flux<ChatEventVO>> supplier = CircuitBreaker.decorateSupplier(
            () -> primaryChatClient.prompt()
                    .user(question)
                    .stream()
                    .chatResponse()
                    .map(this::toChatEventVO),
            circuitBreaker
        );
        
        try {
            return supplier.get();
        } catch (CallNotPermittedException e) {
            log.warn("Circuit breaker is open, using fallback");
            // 熔断器打开，使用降级服务
            return fallbackChatClient.prompt()
                    .user(question)
                    .stream()
                    .chatResponse()
                    .map(this::toChatEventVO);
        }
    }
}
```

4. **限流器**:

```java
@Service
public class RateLimitedChatService {
    
    private final RateLimiter rateLimiter;
    
    public Flux<ChatEventVO> chat(String question, String sessionId) {
        Supplier<Flux<ChatEventVO>> supplier = RateLimiter.decorateSupplier(
            () -> chatClient.prompt()
                    .user(question)
                    .stream()
                    .chatResponse()
                    .map(this::toChatEventVO),
            rateLimiter
        );
        
        try {
            return supplier.get();
        } catch (RequestNotPermittedException e) {
            log.warn("Rate limit exceeded");
            return Flux.just(ChatEventVO.builder()
                    .eventType("ERROR")
                    .eventData("请求过于频繁，请稍后再试")
                    .build());
        }
    }
}
```

**监控和告警：**

```java
@Component
public class CircuitBreakerMonitor {
    
    @EventListener
    public void onCircuitBreakerOpen(CircuitBreakerOpenEvent event) {
        log.error("Circuit breaker opened: {}", event);
        // 发送告警
        alertService.sendAlert("AI服务熔断器已打开");
    }
    
    @EventListener
    public void onCircuitBreakerHalfOpen(CircuitBreakerHalfOpenEvent event) {
        log.info("Circuit breaker half-open: {}", event);
    }
    
    @EventListener
    public void onCircuitBreakerClosed(CircuitBreakerClosedEvent event) {
        log.info("Circuit breaker closed: {}", event);
    }
}
```

---

## 4. 性能优化

### 4.1 初级题目

#### Q23: 如何优化Redis的性能？

**参考答案：**

**Redis性能优化策略：**

1. **连接池配置**:

```yaml
spring:
  redis:
    lettuce:
      pool:
        max-active: 50
        max-idle: 20
        min-idle: 5
        max-wait: 3000ms
```

2. **Pipeline使用**:

```java
public class OptimizedRedisChatMemory implements ChatMemory {
    
    @Override
    public void add(String conversationId, List<Message> messages) {
        String key = this.getKey(conversationId);
        
        // 使用Pipeline批量执行
        this.stringRedisTemplate.executePipelined((RedisCallback<Object>) connection -> {
            messages.forEach(message -> {
                connection.rPush(key.getBytes(), MessageUtil.toJson(message).getBytes());
            });
            return null;
        });
    }
}
```

3. **数据压缩**:

```java
public class CompressedRedisChatMemory implements ChatMemory {
    
    @Override
    public void add(String conversationId, List<Message> messages) {
        String key = this.getKey(conversationId);
        
        messages.forEach(message -> {
            // 压缩消息
            String json = MessageUtil.toJson(message);
            byte[] compressed = GzipUtil.compress(json);
            
            this.stringRedisTemplate.opsForValue().set(key, compressed);
        });
    }
    
    @Override
    public List<Message> get(String conversationId, int lastN) {
        String key = this.getKey(conversationId);
        byte[] compressed = (byte[]) this.stringRedisTemplate.opsForValue().get(key);
        
        // 解压缩
        String json = GzipUtil.decompress(compressed);
        return JSONUtil.toList(json, Message.class);
    }
}
```

4. **过期策略**:

```java
public void add(String conversationId, List<Message> messages) {
    String key = this.getKey(conversationId);
    var listOperations = this.stringRedisTemplate.boundListOps(key);
    messages.forEach(message -> listOperations.rightPush(MessageUtil.toJson(message)));
    
    // 设置过期时间：7天
    listOperations.expire(7, TimeUnit.DAYS);
}
```

---

#### Q24: 如何优化大模型调用的性能？

**参考答案：**

**大模型调用优化策略：**

1. **批量处理**:

```java
@Service
public class BatchChatService {
    
    private final ChatClient chatClient;
    
    public List<String> batchChat(List<String> questions) {
        // 批量调用大模型
        return questions.parallelStream()
                .map(question -> chatClient.prompt()
                        .user(question)
                        .call()
                        .content())
                .collect(Collectors.toList());
    }
}
```

2. **缓存响应**:

```java
@Service
public class CachedChatService {
    
    private final ChatClient chatClient;
    private final CacheManager cacheManager;
    
    public String chat(String question) {
        String cacheKey = "chat:" + DigestUtils.md5Hex(question);
        
        // 尝试从缓存获取
        Cache cache = cacheManager.getCache("chatCache");
        String cached = cache.get(cacheKey, String.class);
        if (cached != null) {
            return cached;
        }
        
        // 调用大模型
        String response = chatClient.prompt()
                .user(question)
                .call()
                .content();
        
        // 缓存结果
        cache.put(cacheKey, response);
        
        return response;
    }
}
```

3. **异步处理**:

```java
@Service
public class AsyncChatService {
    
    private final ChatClient chatClient;
    
    @Async
    public CompletableFuture<String> chatAsync(String question) {
        String response = chatClient.prompt()
                .user(question)
                .call()
                .content();
        return CompletableFuture.completedFuture(response);
    }
    
    public Flux<String> chatStreamAsync(String question) {
        return chatClient.prompt()
                .user(question)
                .stream()
                .content()
                .subscribeOn(Schedulers.boundedElastic());
    }
}
```

4. **模型选择**:

```java
@Service
public class SmartModelChatService {
    
    private final ChatClient fastModel;  // 快速模型
    private final ChatClient accurateModel;  // 准确模型
    
    public String chat(String question) {
        // 根据问题复杂度选择模型
        if (isSimpleQuestion(question)) {
            return fastModel.prompt()
                    .user(question)
                    .call()
                    .content();
        } else {
            return accurateModel.prompt()
                    .user(question)
                    .call()
                    .content();
        }
    }
    
    private boolean isSimpleQuestion(String question) {
        // 简单问题：长度短、无复杂逻辑
        return question.length() < 50 && !question.contains("为什么") && !question.contains("如何");
    }
}
```

---

### 4.2 中级题目

#### Q25: 如何实现对话历史的智能压缩？

**参考答案：**

**对话历史压缩策略：**

1. **消息摘要**: 对长对话进行摘要
2. **滑动窗口**: 只保留最近N条消息
3. **重要性过滤**: 过滤掉不重要的消息
4. **分层存储**: 重要消息和普通消息分开存储

**实现方案：**

1. **消息摘要**:

```java
@Service
public class MessageSummarizationService {
    
    private final ChatClient chatClient;
    
    public String summarizeMessages(List<Message> messages) {
        if (messages.size() <= 10) {
            return null;
        }
        
        // 对前N条消息进行摘要
        List<Message> oldMessages = messages.subList(0, messages.size() - 10);
        String summary = chatClient.prompt()
                .system("请对以下对话历史进行摘要，保留关键信息，不超过100字")
                .user(oldMessages.toString())
                .call()
                .content();
        
        return summary;
    }
}
```

2. **智能窗口**:

```java
public class SmartWindowMemory implements ChatMemory {
    
    private final int baseWindowSize = 10;
    private final int maxWindowSize = 30;
    private final ChatMemory delegate;
    
    @Override
    public List<Message> get(String conversationId, int lastN) {
        List<Message> messages = delegate.get(conversationId, lastN);
        
        // 根据对话复杂度动态调整窗口大小
        int windowSize = calculateWindowSize(messages);
        
        if (messages.size() > windowSize) {
            return messages.subList(messages.size() - windowSize, messages.size());
        }
        
        return messages;
    }
    
    private int calculateWindowSize(List<Message> messages) {
        // 分析对话复杂度
        int complexity = analyzeComplexity(messages);
        
        if (complexity < 3) {
            return baseWindowSize;  // 简单对话，窗口小
        } else if (complexity < 7) {
            return (baseWindowSize + maxWindowSize) / 2;  // 中等对话，窗口中等
        } else {
            return maxWindowSize;  // 复杂对话，窗口大
        }
    }
    
    private int analyzeComplexity(List<Message> messages) {
        // 分析对话的复杂度
        int complexity = 0;
        
        for (Message message : messages) {
            String content = message.getText();
            
            // 长度超过100字，复杂度+1
            if (content.length() > 100) {
                complexity++;
            }
            
            // 包含"为什么"、"如何"等词，复杂度+1
            if (content.contains("为什么") || content.contains("如何")) {
                complexity++;
            }
        }
        
        return complexity;
    }
}
```

3. **分层存储**:

```java
public class LayeredRedisChatMemory implements ChatMemory {
    
    private static final String IMPORTANT_PREFIX = "CHAT_IMP:";
    private static final String NORMAL_PREFIX = "CHAT_NOR:";
    
    @Override
    public void add(String conversationId, List<Message> messages) {
        messages.forEach(message -> {
            String key;
            
            // 判断消息重要性
            if (isImportantMessage(message)) {
                key = IMPORTANT_PREFIX + conversationId;
            } else {
                key = NORMAL_PREFIX + conversationId;
            }
            
            var listOperations = this.stringRedisTemplate.boundListOps(key);
            listOperations.rightPush(MessageUtil.toJson(message));
        });
    }
    
    @Override
    public List<Message> get(String conversationId, int lastN) {
        // 优先加载重要消息
        String importantKey = IMPORTANT_PREFIX + conversationId;
        String normalKey = NORMAL_PREFIX + conversationId;
        
        List<Message> importantMessages = getMessages(importantKey, lastN / 2);
        List<Message> normalMessages = getMessages(normalKey, lastN / 2);
        
        // 合并重要消息和普通消息
        List<Message> allMessages = new ArrayList<>();
        allMessages.addAll(importantMessages);
        allMessages.addAll(normalMessages);
        
        return allMessages;
    }
    
    private boolean isImportantMessage(Message message) {
        String content = message.getText();
        
        // 包含"重要"、"记住"等词，标记为重要
        return content.contains("重要") || content.contains("记住") || content.contains("关键");
    }
}
```

---

#### Q26: 如何实现向量检索的性能优化？

**参考答案：**

**向量检索优化策略：**

1. **索引优化**: 合理设置向量索引参数
2. **查询优化**: 优化查询参数和过滤条件
3. **缓存优化**: 缓存常用查询结果
4. **混合检索**: 结合向量检索和关键词检索

**实现方案：**

1. **索引优化**:

```java
@Configuration
public class ElasticsearchConfig {
    
    @Bean
    public VectorStore vectorStore(RestClient restClient) {
        ElasticsearchVectorStoreConfig config = ElasticsearchVectorStoreConfig.builder()
                .withIndexName("course-index")
                .withSimilarityFunction("cosine")  // 使用余弦相似度
                .withDimensions(1536)  // 向量维度
                .build();
        
        return new ElasticsearchVectorStore(restClient, config);
    }
}
```

2. **查询优化**:

```java
@Service
public class OptimizedVectorSearchService {
    
    private final VectorStore vectorStore;
    
    public List<Document> search(String query, int topK) {
        SearchRequest searchRequest = SearchRequest.builder()
                .query(query)
                .topK(topK)
                .similarityThreshold(0.7)  // 相似度阈值
                .filterExpression("status == 'PUBLISHED'")  // 过滤条件
                .build();
        
        return vectorStore.similaritySearch(searchRequest);
    }
}
```

3. **缓存优化**:

```java
@Service
public class CachedVectorSearchService {
    
    private final VectorStore vectorStore;
    private final CacheManager cacheManager;
    
    public List<Document> search(String query, int topK) {
        String cacheKey = "vector:" + DigestUtils.md5Hex(query + ":" + topK);
        
        // 尝试从缓存获取
        Cache cache = cacheManager.getCache("vectorCache");
        List<Document> cached = cache.get(cacheKey, List.class);
        if (cached != null) {
            return cached;
        }
        
        // 执行向量检索
        List<Document> documents = vectorStore.similaritySearch(
            SearchRequest.builder()
                    .query(query)
                    .topK(topK)
                    .build()
        );
        
        // 缓存结果
        cache.put(cacheKey, documents);
        
        return documents;
    }
}
```

4. **混合检索**:

```java
@Service
public class HybridSearchService {
    
    private final VectorStore vectorStore;
    private final SearchService searchService;
    
    public List<Document> hybridSearch(String query, int topK) {
        // 向量检索
        List<Document> vectorResults = vectorStore.similaritySearch(
            SearchRequest.builder()
                    .query(query)
                    .topK(topK * 2)
                    .build()
        );
        
        // 关键词检索
        List<Document> keywordResults = searchService.search(query, topK * 2);
        
        // 合并结果
        Map<String, Document> merged = new LinkedHashMap<>();
        vectorResults.forEach(doc -> merged.put(doc.getId(), doc));
        keywordResults.forEach(doc -> merged.put(doc.getId(), doc));
        
        // 返回前topK个结果
        return new ArrayList<>(merged.values()).subList(0, Math.min(topK, merged.size()));
    }
}
```

---

### 4.3 高级题目

#### Q27: 如何实现AIGC系统的全链路监控？

**参考答案：**

**全链路监控策略：**

1. **请求监控**: 监控请求量、响应时间、错误率
2. **AI服务监控**: 监控大模型调用情况
3. **资源监控**: 监控CPU、内存、网络等资源使用
4. **业务监控**: 监控智能体调用、工具调用等业务指标

**实现方案：**

1. **请求监控**:

```java
@Aspect
@Component
public class RequestMonitorAspect {
    
    @Around("execution(* com.zhixue.aigc.controller..*(..))")
    public Object monitorRequest(ProceedingJoinPoint joinPoint) throws Throwable {
        long startTime = System.currentTimeMillis();
        
        try {
            Object result = joinPoint.proceed();
            
            long duration = System.currentTimeMillis() - startTime;
            
            // 记录请求指标
            Metrics.counter("aigc.request.count").increment();
            Metrics.timer("aigc.request.duration").record(duration, TimeUnit.MILLISECONDS);
            
            if (duration > 3000) {
                log.warn("Slow request: {}ms", duration);
            }
            
            return result;
        } catch (Exception e) {
            Metrics.counter("aigc.request.error").increment();
            throw e;
        }
    }
}
```

2. **AI服务监控**:

```java
@Component
public class AIServiceMonitor {
    
    private final MeterRegistry meterRegistry;
    
    public void monitorAICall(String model, int tokens, long duration) {
        // 记录模型调用
        Metrics.counter("aigc.ai.call", "model", model).increment();
        
        // 记录token消耗
        Metrics.counter("aigc.ai.tokens", "model", model).increment(tokens);
        
        // 记录响应时间
        Metrics.timer("aigc.ai.duration", "model", model).record(duration, TimeUnit.MILLISECONDS);
        
        // 记录成本
        double cost = calculateCost(model, tokens);
        Metrics.gauge("aigc.ai.cost", cost);
    }
    
    private double calculateCost(String model, int tokens) {
        // 计算成本
        if (model.startsWith("gpt-4")) {
            return tokens * 0.00003;  // GPT-4成本
        } else if (model.startsWith("qwen")) {
            return tokens * 0.00001;  // 通义千问成本
        }
        return 0;
    }
}
```

3. **资源监控**:

```java
@Component
public class ResourceMonitor {
    
    @Scheduled(fixedRate = 5000)
    public void monitorResources() {
        // CPU使用率
        double cpuUsage = getCpuUsage();
        Metrics.gauge("aigc.cpu.usage", cpuUsage);
        
        // 内存使用率
        double memoryUsage = getMemoryUsage();
        Metrics.gauge("aigc.memory.usage", memoryUsage);
        
        // Redis连接数
        long redisConnections = getRedisConnections();
        Metrics.gauge("aigc.redis.connections", redisConnections);
        
        // 告警
        if (cpuUsage > 80 || memoryUsage > 80) {
            alertService.sendAlert("资源使用率过高");
        }
    }
}
```

4. **业务监控**:

```java
@Component
public class BusinessMonitor {
    
    public void monitorAgentCall(AgentTypeEnum agentType, long duration) {
        // 记录智能体调用
        Metrics.counter("aigc.agent.call", "type", agentType.name()).increment();
        
        // 记录响应时间
        Metrics.timer("aigc.agent.duration", "type", agentType.name()).record(duration, TimeUnit.MILLISECONDS);
    }
    
    public void monitorToolCall(String toolName, long duration) {
        // 记录工具调用
        Metrics.counter("aigc.tool.call", "name", toolName).increment();
        
        // 记录响应时间
        Metrics.timer("aigc.tool.duration", "name", toolName).record(duration, TimeUnit.MILLISECONDS);
    }
}
```

**监控大盘：**

```java
@RestController
@RequestMapping("/monitor")
public class MonitorController {
    
    @GetMapping("/metrics")
    public Map<String, Object> getMetrics() {
        Map<String, Object> metrics = new HashMap<>();
        
        // 请求指标
        metrics.put("request", getRequestMetrics());
        
        // AI服务指标
        metrics.put("ai", getAIMetrics());
        
        // 资源指标
        metrics.put("resource", getResourceMetrics());
        
        // 业务指标
        metrics.put("business", getBusinessMetrics());
        
        return metrics;
    }
    
    private Map<String, Object> getRequestMetrics() {
        Map<String, Object> metrics = new HashMap<>();
        metrics.put("count", Metrics.counter("aigc.request.count").count());
        metrics.put("avgDuration", Metrics.timer("aigc.request.duration").mean());
        metrics.put("errorRate", Metrics.counter("aigc.request.error").count() / Metrics.counter("aigc.request.count").count());
        return metrics;
    }
}
```

---

## 5. 场景问题

### 5.1 初级题目

#### Q28: 用户反馈AI回答不准确，如何排查？

**参考答案：**

**排查步骤：**

1. **检查系统提示词**: 确认系统提示词是否准确
2. **检查上下文**: 确认历史消息是否正确加载
3. **检查工具调用**: 确认工具是否正确调用
4. **检查向量检索**: 确认检索结果是否相关
5. **检查模型参数**: 确认温度、top_p等参数是否合理

**排查工具：**

```java
@Component
public class DebugAdvisor implements CallAroundAdvisor {
    
    @Override
    public AdvisedResponse aroundCall(AdvisedRequest advisedRequest, CallAroundAdvisorChain chain) {
        // 记录请求详情
        log.info("Request: {}", advisedRequest);
        
        AdvisedResponse response = chain.nextAroundCall(advisedRequest);
        
        // 记录响应详情
        log.info("Response: {}", response);
        
        return response;
    }
}
```

---

#### Q29: 如何处理AI服务的限流？

**参考答案：**

**限流处理策略：**

1. **客户端限流**: 控制请求频率
2. **服务端限流**: 使用限流器控制请求
3. **降级处理**: 限流时返回友好提示
4. **重试机制**: 限流后自动重试

**实现方案：**

```java
@Service
public class RateLimitedChatService {
    
    private final RateLimiter rateLimiter;
    
    public Flux<ChatEventVO> chat(String question, String sessionId) {
        Supplier<Flux<ChatEventVO>> supplier = RateLimiter.decorateSupplier(
            () -> chatClient.prompt()
                    .user(question)
                    .stream()
                    .chatResponse()
                    .map(this::toChatEventVO),
            rateLimiter
        );
        
        try {
            return supplier.get();
        } catch (RequestNotPermittedException e) {
            log.warn("Rate limit exceeded");
            return Flux.just(ChatEventVO.builder()
                    .eventType("ERROR")
                    .eventData("请求过于频繁，请稍后再试")
                    .build());
        }
    }
}
```

---

### 5.2 中级题目

#### Q30: 如何实现AI回答的实时修正？

**参考答案：**

**实时修正策略：**

1. **用户反馈**: 收集用户对AI回答的反馈
2. **实时修正**: 根据反馈实时修正AI回答
3. **学习优化**: 基于反馈优化系统提示词

**实现方案：**

1. **反馈收集**:

```java
@RestController
@RequestMapping("/feedback")
public class FeedbackController {
    
    @PostMapping
    public void submitFeedback(@RequestBody FeedbackDTO feedback) {
        // 保存用户反馈
        feedbackService.save(feedback);
        
        // 实时修正
        if (feedback.isNegative()) {
            correctionService.correct(feedback);
        }
    }
}
```

2. **实时修正**:

```java
@Service
public class CorrectionService {
    
    public void correct(FeedbackDTO feedback) {
        // 分析反馈原因
        String reason = analyzeFeedback(feedback);
        
        // 修正AI回答
        if ("不准确".equals(reason)) {
            improveAccuracy(feedback);
        } else if ("不相关".equals(reason)) {
            improveRelevance(feedback);
        }
    }
    
    private void improveAccuracy(FeedbackDTO feedback) {
        // 优化系统提示词
        String currentPrompt = systemPromptConfig.getChatSystemMessage().get();
        String improvedPrompt = improvePrompt(currentPrompt, feedback);
        systemPromptConfig.getChatSystemMessage().set(improvedPrompt);
    }
}
```

---

#### Q31: 如何实现多轮对话的上下文管理？

**参考答案：**

**多轮对话上下文管理策略：**

1. **上下文注入**: 将历史消息注入到大模型
2. **上下文压缩**: 对长对话进行摘要
3. **上下文过滤**: 过滤掉不重要的消息
4. **上下文优化**: 优化上下文结构，提高理解能力

**实现方案：**

```java
@Service
public class ContextManagementService {
    
    private final ChatMemory chatMemory;
    
    public List<Message> buildContext(String sessionId) {
        String conversationId = ChatService.getConversationId(sessionId);
        
        // 获取历史消息
        List<Message> history = chatMemory.get(conversationId, 1000);
        
        // 过滤重要消息
        List<Message> importantMessages = filterImportantMessages(history);
        
        // 压缩长对话
        List<Message> compressedContext = compressLongConversation(importantMessages);
        
        return compressedContext;
    }
    
    private List<Message> filterImportantMessages(List<Message> messages) {
        return messages.stream()
                .filter(this::isImportant)
                .collect(Collectors.toList());
    }
    
    private boolean isImportant(Message message) {
        String content = message.getText();
        
        // 包含关键词的消息更重要
        return content.contains("重要") || 
               content.contains("记住") || 
               content.contains("关键") ||
               content.contains("需求");
    }
    
    private List<Message> compressLongConversation(List<Message> messages) {
        if (messages.size() <= 20) {
            return messages;
        }
        
        // 对前N条消息进行摘要
        List<Message> oldMessages = messages.subList(0, messages.size() - 20);
        String summary = summarizeMessages(oldMessages);
        
        // 构建压缩后的上下文
        List<Message> compressed = new ArrayList<>();
        compressed.add(new SystemMessage("对话摘要: " + summary));
        compressed.addAll(messages.subList(messages.size() - 20, messages.size()));
        
        return compressed;
    }
}
```

---

### 5.3 高级题目

#### Q32: 如何实现AI模型的A/B测试？

**参考答案：**

**A/B测试策略：**

1. **流量分配**: 将用户分配到不同的模型
2. **效果对比**: 对比不同模型的效果
3. **自动切换**: 根据效果自动切换模型
4. **数据分析**: 分析不同模型的优劣

**实现方案：**

1. **流量分配**:

```java
@Service
public class ABTestService {
    
    private final int MODEL_A_PERCENTAGE = 50;
    
    public ChatClient getModel(Long userId) {
        // 基于用户ID分配模型
        int hash = Math.abs(userId.hashCode());
        
        if (hash % 100 < MODEL_A_PERCENTAGE) {
            return modelA;  // 通义千问
        } else {
            return modelB;  // OpenAI GPT-4
        }
    }
}
```

2. **效果对比**:

```java
@Component
public class ABTestMonitor {
    
    public void compareModels() {
        // 获取模型A的指标
        Metrics modelAMetrics = collectMetrics("modelA");
        
        // 获取模型B的指标
        Metrics modelBMetrics = collectMetrics("modelB");
        
        // 对比指标
        if (modelAMetrics.getSatisfaction() > modelBMetrics.getSatisfaction()) {
            log.info("Model A performs better");
            // 增加模型A的流量
            increaseModelATraffic();
        } else {
            log.info("Model B performs better");
            // 增加模型B的流量
            increaseModelBTraffic();
        }
    }
}
```

---

## 6. 实战案例

### 6.1 案例一：优化对话响应时间

**问题描述：**

用户反馈对话响应时间过长，平均响应时间超过5秒，影响用户体验。

**解决方案：**

1. **问题分析**:
   - 分析日志发现大模型调用耗时占80%
   - 工具调用耗时占15%
   - 其他处理耗时占5%

2. **优化措施**:
   - 使用更快的模型（qwen-turbo替代qwen-max）
   - 优化工具调用，使用批量查询
   - 增加Redis缓存，缓存常用查询结果
   - 优化Advisor执行顺序，减少不必要的处理

3. **实施效果**:
   - 平均响应时间从5秒降低到2秒
   - 用户满意度提升30%

**代码实现：**

```java
@Service
public class OptimizedChatService {
    
    private final ChatClient fastModel;
    private final CacheManager cacheManager;
    
    public Flux<ChatEventVO> chat(String question, String sessionId) {
        String cacheKey = "chat:" + DigestUtils.md5Hex(question);
        
        // 尝试从缓存获取
        Cache cache = cacheManager.getCache("chatCache");
        String cached = cache.get(cacheKey, String.class);
        if (cached != null) {
            return Flux.just(ChatEventVO.builder()
                    .eventType("DATA")
                    .eventData(cached)
                    .build());
        }
        
        // 使用快速模型
        return fastModel.prompt()
                .user(question)
                .stream()
                .chatResponse()
                .map(response -> {
                    String text = response.getResult().getOutput().getText();
                    
                    // 缓存结果
                    cache.put(cacheKey, text);
                    
                    return ChatEventVO.builder()
                            .eventType("DATA")
                            .eventData(text)
                            .build();
                });
    }
}
```

---

### 6.2 案例二：实现智能体动态加载

**问题描述：**

系统需要支持动态加载新的智能体，无需重启服务。

**解决方案：**

1. **设计思路**:
   - 使用Spring的BeanFactory动态注册智能体
   - 通过配置文件定义智能体信息
   - 支持热加载新的智能体

2. **实现方案**:

```java
@Service
public class DynamicAgentService {
    
    private final ConfigurableApplicationContext applicationContext;
    private final Map<String, Agent> agentCache = new ConcurrentHashMap<>();
    
    public void loadAgent(String agentName, String className) {
        try {
            // 动态加载类
            Class<?> clazz = Class.forName(className);
            
            // 创建Bean定义
            BeanDefinitionBuilder builder = BeanDefinitionBuilder.genericBeanDefinition(clazz);
            AbstractBeanDefinition beanDefinition = builder.getBeanDefinition();
            
            // 注册Bean
            applicationContext.registerBeanDefinition(agentName, beanDefinition);
            
            // 获取Bean
            Agent agent = (Agent) applicationContext.getBean(agentName);
            
            // 缓存智能体
            agentCache.put(agentName, agent);
            
            log.info("Agent loaded successfully: {}", agentName);
        } catch (Exception e) {
            log.error("Failed to load agent: {}", agentName, e);
        }
    }
    
    public Agent getAgent(String agentName) {
        return agentCache.get(agentName);
    }
}
```

3. **配置示例**:

```yaml
agents:
  - name: "WeatherAgent"
    class: "com.zhixue.aigc.agent.WeatherAgent"
  - name: "NewsAgent"
    class: "com.zhixue.aigc.agent.NewsAgent"
```

---

### 6.3 案例三：实现多语言支持

**问题描述：**

系统需要支持多语言，用户可以选择不同的语言进行对话。

**解决方案：**

1. **设计思路**:
   - 使用OpenCC4j进行简繁转换
   - 不同语言使用不同的系统提示词
   - 支持语言检测和自动切换

2. **实现方案**:

```java
@Service
public class MultiLanguageChatService {
    
    private final ChatClient chatClient;
    private final SystemPromptConfig systemPromptConfig;
    
    public Flux<ChatEventVO> chat(String question, String sessionId, String language) {
        // 检测语言
        String detectedLanguage = detectLanguage(question);
        
        // 使用对应的系统提示词
        String systemPrompt = getSystemPrompt(language);
        
        // 简繁转换
        String convertedQuestion = convertText(question, language);
        
        return chatClient.prompt()
                .system(systemPrompt)
                .user(convertedQuestion)
                .stream()
                .chatResponse()
                .map(response -> {
                    String text = response.getResult().getOutput().getText();
                    
                    // 转换回用户语言
                    String convertedText = convertText(text, language);
                    
                    return ChatEventVO.builder()
                            .eventType("DATA")
                            .eventData(convertedText)
                            .build();
                });
    }
    
    private String detectLanguage(String text) {
        // 使用语言检测库
        return LanguageDetector.detect(text);
    }
    
    private String getSystemPrompt(String language) {
        switch (language) {
            case "zh-CN":
                return systemPromptConfig.getChatSystemMessage().get();
            case "zh-TW":
                return systemPromptConfig.getTraditionalChineseSystemMessage().get();
            case "en":
                return systemPromptConfig.getEnglishSystemMessage().get();
            default:
                return systemPromptConfig.getChatSystemMessage().get();
        }
    }
    
    private String convertText(String text, String language) {
        if ("zh-TW".equals(language)) {
            return ZhConverterUtil.toTraditional(text);
        } else if ("zh-CN".equals(language)) {
            return ZhConverterUtil.toSimple(text);
        }
        return text;
    }
}
```

---

## 附录

### A. 常用技术术语

| 术语 | 英文 | 解释 |
|------|------|------|
| 智能体 | Agent | 能够自主执行任务的AI程序 |
| 路由 | Routing | 根据规则或算法选择合适的处理路径 |
| 记忆 | Memory | 存储和检索历史信息的能力 |
| 工具调用 | Function Calling | AI调用外部工具获取信息 |
| 向量检索 | Vector Search | 基于向量相似度的信息检索 |
| RAG | Retrieval-Augmented Generation | 检索增强生成 |
| SSE | Server-Sent Events | 服务端推送事件的技术 |
| 流式响应 | Streaming Response | 分块返回响应，实时显示 |
| 降级 | Fallback | 主服务不可用时使用备用方案 |
| 熔断 | Circuit Breaker | 错误率过高时暂时停止调用 |
| 限流 | Rate Limiting | 控制请求频率，避免过载 |

### B. 推荐学习资源

1. **Spring AI官方文档**: https://docs.spring.io/spring-ai/reference/
2. **阿里云通义千问文档**: https://help.aliyun.com/zh/dashscope/
3. **OpenAI API文档**: https://platform.openai.com/docs/
4. **Reactor文档**: https://projectreactor.io/docs
5. **Redis文档**: https://redis.io/documentation
6. **Elasticsearch文档**: https://www.elastic.co/guide/

### C. 面试准备建议

1. **理解架构**: 深入理解tj-aigc的架构设计
2. **熟悉代码**: 阅读核心代码，理解实现细节
3. **实践项目**: 自己动手实现类似功能
4. **准备案例**: 准备一些实际案例和解决方案
5. **关注热点**: 关注AI领域的最新技术和趋势

---

**文档版本**: v1.0  
**最后更新**: 2024-01-01  
**维护者**: 智学在线技术团队

# AI 应用开发实习 — 面试重点（Agent / RAG / GraphRAG）

> 本文档对应 `docs/面试背诵资料.md` 里缺失的 AI 部分，全部基于项目真实代码实现。
> 面试岗位：AI 应用开发实习（JD 核心：大模型、Embedding、向量数据库、RAG、Prompt Engineering、AI 问答应用完整链路）。

---

## 一、自我介绍（AI 岗位版，30 秒）

> 我叫陈泊融，计算机科学与技术大三在读，主要做 Java 后端，但对 AI 应用开发很感兴趣。
> 我在课程项目里独立做了两个 AI 相关系统：一个是基于 LangChain4j 的 12306 智能订票助手，实现了 Agent 订票、RAG 知识问答和 GraphRAG 图谱问答三套能力；另一个是 Python 写的 AI 学习辅助系统，自己训练了公式检测模型并接入了大模型做课本翻译和讲解。
> 我理解 RAG、Embedding、向量检索、Function Calling 的完整原理，不只是会调 API，欢迎您多问问我项目里的实现细节。

---

## 二、AI 能力总览（一句话版）

| 能力 | 技术 | 项目落点 |
|------|------|----------|
| **智能订票 Agent** | LangChain4j `AiServices` + Function Calling | `/ai/chat`，5 个订票工具 + 1 个知识库工具 |
| **RAG 知识问答** | 文档摄入 → 切块 → Embedding → pgvector 检索 → LLM 生成 | `/rag/chat` |
| **GraphRAG 图谱问答** | Neo4j 图模型 + Cypher 多跳推理 + 向量混合 | `/rag/graph/chat` |
| **大模型接入** | DeepSeek（对话）+ SiliconFlow bge-large-zh（向量） | `LangChain4jConfig` |

---

## 三、AI 原理八股

### Q1: 什么是 Embedding？为什么能用来做相似度匹配？

**答**：Embedding 是把文字/图像转成**固定维度的向量**（我们项目是 1024 维）。大模型学习出"语义相近的词在向量空间里距离也近"，比如"北京"和"首都"的向量夹角很小，"北京"和"苹果"夹角很大。

检索时把用户问题也转成向量，和库里所有向量算**余弦相似度**，得分高的就是语义相关的文本。这就是 RAG 能"模糊检索"、而普通 SQL 只能"精确匹配"的根本区别。

**追问：向量怎么算相似度？**
余弦相似度 = 两个向量的夹角余弦，`cos θ = (A·B) / (|A|×|B|)`，只关心方向不关心模长。pgvector 里用 `<=>` 运算符表示余弦距离，`findRelevant` 底层就转成这条 SQL。

### Q2: 什么是 RAG？为什么需要它？

**答**：RAG = Retrieval-Augmented Generation = **检索增强生成**。核心思路：不直接让大模型凭记忆回答，而是先从外部知识库里检索出相关资料，把资料和问题一起塞进提示词，让大模型**基于资料**回答。

**为什么要 RAG？** 三个原因：
1. **知识时效性**：大模型训练数据有截止日期，新规则/内部政策它不知道
2. **解决幻觉**：直接问模型容易一本正经胡说八道，给了资料做约束就不容易编
3. **私有数据**：业务文档、公司政策不能拿去训练模型，但可以通过检索注入到上下文

### Q3: RAG 完整流程是什么？你们项目怎么实现的？

**答**：分**离线摄入**和**在线问答**两段。

**离线摄入（DocumentIngestService）**：
1. 把知识文档（退改签规则、学生票政策等）切成小块，`CHUNK_SIZE = 500` 字符、重叠 `50` 字符（重叠保证跨块边界的信息不丢）
2. 每块用向量模型转成 1024 维向量
3. 连同样本元数据（标题、分类）存进 pgvector 的 `embedding_store` 表，每块一行

**在线问答（RagService.answer）**：
1. 用户问题 → 向量模型转向量
2. `embeddingStore.findRelevant(queryEmbedding, topK=4, 阈值=0.35)` 找出最相关的 4 个知识块
3. 把知识块带来源标注拼进提示词（System 提示词约束"只按资料回答，没有就说不存在，严禁编造"）
4. LLM 综合资料生成答案

**追问：为什么 topK 取 4、阈值取 0.35？**
topK 太小召回不全，太大噪声多浪费 token。阈值 0.35 是过滤低相关块——分数低于它说明根本不相关，喂给 LLM 只会干扰答案。

### Q4: 什么是 Function Calling？Agent 是怎么工作的？

**答**：Function Calling 是让大模型**学会调用外部工具**的机制。把工具定义（方法名、参数、用途）以 JSON Schema 形式告诉模型，模型判断"完成这个任务需要调哪个工具、填什么参数"，返回一个工具调用请求，程序执行后把结果回填给模型，模型再基于结果继续生成，**直到完成任务或无法继续**。

**我们项目的完整链路**（"帮我订一张明天北京到上海最便宜的票"）：
1. 用户消息进入 `AiServices.builder().chatLanguageModel(deepseek).tools(订票工具, 知识库工具)` 构建的 Assistant
2. 模型先调 `searchTrains(北京, 上海, 日期)` 查余票
3. 拿到车次列表 → 模型可能再调 `bookTicket(...)` 下单
4. 拿到下单结果 → 模型整理成一句话回答用户

工具注册：`TrainBookingTools` 里 5 个方法标了 `@Tool`（searchTrains/bookTicket/listTravellers/queryOrders/cancelTicket），`RagTools.searchKnowledge` 是第 6 个。LangChain4j 根据方法签名 + `@P` 注解自动生成参数 Schema 发给模型。

**追问：为什么不手写 Function Calling 循环？**
手写要自己拼 messages、循环解析 tool_calls、手工回填工具结果、判断何时结束。`AiServices` 内部把这些全封装了，多轮循环自动完成，代码量小一个数量级。

### Q5: 什么是 GraphRAG？和普通 RAG 有什么区别？

**答**：普通 RAG 按**文字相似度**检索，答不了**关系推理**类问题。比如"G3 途经哪些城市""北京到上海有哪些直达车次"——知识库里没有"车次停靠表"这种结构化数据，向量检索根本找不到。

GraphRAG = **图谱关系推理 + 向量语义检索**混合：
- **图谱部分**：把数据建成 Neo4j 图（车次-停靠-车站-城市-省份），用 Cypher 顺着边做多跳查询，得到**精确**的结构化事实
- **向量部分**：复用普通 RAG 检索规则类文本（退改签政策等）
- **合并**：两者都塞进提示词，让 LLM 综合回答

**一句话总结**：RAG 查"文本相似"，GraphRAG 查"关系事实"，互补。

### Q6: 你们的 Neo4j 图模型和 Cypher 怎么设计的？

**答**：图模型是"实体-关系"：

```
(Station 车站) -[:IN_CITY]-> (City 城市) -[:IN_PROVINCE]-> (Province 省份)
(Train 车次)  -[:STOPS_AT {seq, relativeMinute, waitMinute}]-> (Station)
```

**建图（GraphService.build）**：全量清空 → 建唯一约束和索引 → 建城市/车站/省份节点和归属边 → 建车次节点和停靠边。7.6 万条停靠记录按 5000 一批 `UNWIND` 批量写入，避免单事务过大。

**查询（Cypher 示例）**：
```cypher
-- G3 途经哪些站（顺着两条边做两跳）
MATCH (t:Train {name: 'G3'})-[r:STOPS_AT]->(s:Station)
OPTIONAL MATCH (s)-[:IN_CITY]->(c:City)
RETURN r.seq, s.name, c.name ORDER BY r.seq

-- 北京到上海直达车次（a.seq < b.seq 保证方向正确）
MATCH (t:Train)-[a:STOPS_AT]->(s1:Station {name: '北京'}),
      (t:Train)-[b:STOPS_AT]->(s2:Station {name: '上海'})
WHERE a.seq < b.seq RETURN DISTINCT t.name

-- 换乘路径（shortestPath 无向遍历，最多 4 跳）
MATCH p = shortestPath((a:Station {name:'北京'})-[:STOPS_AT*..4]-(b:Station {name:'上海'}))
RETURN p
```

**追问：为什么用 OPTIONAL MATCH 而不是 MATCH？**
原始数据有缺口——很多城市的 `province_id` 是 NULL。用 `MATCH` 会把这些站整个过滤掉，`OPTIONAL MATCH` 匹配不到就置 null，站照样返回。

### Q7: GraphRAG 的四步流程？实体抽取为什么用 LLM 不用正则？

**答**（GraphRagService.answer）：
1. **实体抽取**：让 LLM 输出一行严格 JSON（fromStation/toStation/trainName/cityName）
2. **图谱查询**：按抽到的实体跑对应 Cypher（有车次名查途经站；有起终点查直达+换乘；只有城市查该城车站）
3. **向量检索**：复用 `RagService.retrieveAsText` 拿知识库文本
4. **拼提示词**：`【图谱检索结果】+【知识库资料】+ 用户问题` → LLM 生成

**为什么用 LLM 抽取实体？** 用户问法千变万化（"明天从北京去上海""帮我看看 G3"），LLM 能理解语义抽出实体；正则只能处理固定句式，问法一变就废。

**追问：LLM 输出不是合法 JSON 怎么办？**
抽取出错时 `try/catch` 返回空 Map → 图谱这路跳过，退化为纯向量检索，系统不炸。这是降级设计。

### Q8: 对话记忆怎么管理？多用户怎么隔离？

**答**：
- **记忆窗口**：`MessageWindowChatMemory.withMaxMessages(20)`，最多保留最近 20 条消息，防上下文超长
- **多会话隔离**：`ConcurrentHashMap<String, Assistant>`，每个 sessionId 一个独立的 Assistant 实例（含独立记忆），互不串话。`computeIfAbsent` 懒创建，前端"清空对话"就 `remove` 掉

### Q9: 为什么用 LangChain4j？为什么不直接用 spring-boot-starter？

**答**：
1. **LangChain4j** 是 Java 版的 LangChain，提供 `AiServices`（声明式 Agent）、`EmbeddingStore`（向量库抽象）、`ChatMemory`（对话记忆）等一整套 LLM 编排能力，比手写 Http 调用 + 拼 prompt 强太多
2. **不用 starter**：官方 starter 只支持 Spring Boot 3.x（jakarta 命名空间），项目是 Boot 2.7.18（javax），直接引会依赖冲突。所以只引核心模块，像配普通 Bean 一样在 `@Configuration` 里手动装配 `ChatLanguageModel` / `EmbeddingModel` / `EmbeddingStore`——这正好是理解框架原理的好方式

**追问：为什么对话用 DeepSeek、向量用 SiliconFlow 的 bge-large-zh？**
DeepSeek 接口是 OpenAI 兼容格式，LangChain4j 的 `OpenAiChatModel` 把 baseUrl 指过去就能复用。向量模型选 bge-large-zh 因为是**中文**向量模型，语义理解比通用模型好，输出 1024 维。

### Q10: 怎么缓解大模型幻觉？

**答**（结合项目）：
1. **System 提示词强约束**：RAG 的 SYSTEM_PROMPT 明确"只使用参考资料中的信息回答，资料中没有的一律回答'抱歉，未找到相关信息'，严禁编造"
2. **检索 + 阈值过滤**：给 LLM 喂的必须是有据可查的知识块，`相似度 < 0.35` 的直接不喂
3. **来源标注**：每个知识块带 `【资料N】来源：标题/分类`，LLM 和用户都能溯源
4. **图谱兜底**：关系型问题走图谱拿精确事实，不靠模型猜

---

## 四、项目 AI 深挖 — 高频追问

### Q11: 你们的 RAG 和 Agent 怎么配合的？（RAG as a Tool）

**答**：把知识库检索包装成一个 `@Tool` 方法 `searchKnowledge(query)`。系统提示词规则："遇到规则/政策类问题时，先调用 searchKnowledge 检索知识库，只依据检索结果回答；检索结果为空就答'抱歉，未找到相关信息'，严禁编造。"

这样 Agent 面对"学生票有什么优惠"这类问题，会主动调工具查知识库而不是凭空回答——**查资料是 Agent 的一个工具**，和查车次、订票是同一套 Function Calling 机制，实现统一。

### Q12: 向量库为什么用 pgvector 而不是单独部署 Milvus/ES？

**答**：
1. **复用现有基础设施**：PostgreSQL 直接开 pgvector 扩展，不用再部署一套向量数据库
2. **事务和 SQL 能力**：向量和业务数据可以在一个库里，还能用 SQL 关联查询
3. **数据量匹配**：演示数据量小（几百个知识块），顺序扫描就够，`useIndex(false)` 不开索引；生产大数据量才需要开 HNSW / IVFFlat 向量索引
4. LangChain4j 的 `PgVectorEmbeddingStore` 一行配置，`datasourceBuilder` 直接复用项目已有的 HikariCP 连接池

### Q13: 建图为什么是"全量重建"而不是增量同步？

**答**：演示项目数据量小（32 省 / 3369 站 / 7.6 万停靠），清空重建最简单、最不易出错——`MATCH (n) DETACH DELETE n` 一下清空，再批量 MERGE。生产级做法是 MySQL binlog → Canal 增量同步到图谱，但那是另一个工程规模，超出演示范围。

### Q14: 图谱建完后怎么验证对没对？

**答**：`/rag/graph/stats` 返回各类型节点/边计数（Province=32、Station=3369、STOPS_AT=76000 等），对照 MySQL 源表行数核对。还踩过一个坑：之前用 `getAllWithProvince`（INNER JOIN）一把建节点，会把"城市没省份"的车站整批丢掉，导致建出大量只有 id 没名字的幽灵车站——改成"城市/车站/省份分三小步建"根治。

### Q15: Agent 下单的完整链路是什么？（要会说）

**答**：
1. 用户说"帮我订明天北京到上海最便宜的票"
2. 模型调 `searchTrains` → 拿到车次/余票/价格列表
3. 模型判断最便宜的 → 调 `bookTicket(北京, 上海, 2026-08-21, 车次)` 
4. `bookTicket` 内部校验登录 → 实名认证 → 取第一个乘车人 → 调 `grabTicket` 下单
5. 模型把订单结果回给用户，并提醒"30 分钟支付"

中间任何一步失败（未登录、没乘车人、没实名），工具直接返回给模型一句提示，模型转述给用户追问信息。

---

## 五、容易翻车的点（面试官爱挖的坑）

| 坑 | 怎么应对 |
|----|----------|
| "RAG 是不是就是搜一下喂给大模型？" | 说清楚摄入（切块/向量化/存库）和问答（检索/拼接/生成）两段，还有阈值、重叠、来源标注这些细节 |
| "向量检索和普通搜索的区别？" | 普通搜索是关键词精确匹配，向量是**语义**匹配——"首都"能搜到"北京" |
| "纯 RAG 答不了什么？" | 关系推理类（途经哪些城市、直达车次）——所以上了 GraphRAG |
| "实体抽取用正则不行吗？" | 用户问法千变万化，LLM 语义抽取才是"实体/关系抽取"的标准做法，但要做降级（抽取出错退纯向量） |
| "为什么不用 spring starter？" | Boot 2.7.18 和 starter 的 Boot 3 冲突，手动装配反而体现理解深度 |
| "延迟消息是不是死信队列？" | **不是**。项目用的是 `rabbitmq_delayed_message_exchange` 延迟交换机插件 + `x-delay` 头，不是 DLX+TTL（旧的背诵资料里 Q3 是错的，以这个为准） |
| "对话历史无限增长怎么办？" | `MessageWindowChatMemory` 固定窗口 20 条，超出自动丢弃最老的 |
| "向量相似度低怎么办？" | 阈值 0.35 过滤，低于就返回"未找到"，宁可答不上来也不编造 |

---

## 六、和岗位 JD 的逐条对齐（面试可以主动提）

| JD 要求 | 我的对应 |
|---------|----------|
| 理解大模型、Embedding、向量数据库、RAG 原理 | 深度实践：Embedding→pgvector→top-k/阈值→生成全链路 |
| 了解 Prompt Engineering | 三套 SYSTEM_PROMPT 都做了强约束：不编造、口语化、带来源 |
| 了解 AI 问答应用完整开发链路 | 摄入→检索→生成→Agent 工具编排→多会话记忆，一条龙 |
| RAG/AI Agent/智能问答经验（加分） | 12306 Agent 已能真实下单订票 |
| LangChain / Spring AI 等框架（加分） | LangChain4j 的 AiServices / EmbeddingStore / ChatMemory 都用过 |
| 知识图谱 / GraphRAG / Neo4j（加分） | Neo4j 图模型 + Cypher 多跳 + 混合检索全实现 |
| Java + Spring Boot（基础） | 整个 12306 就是 Java 17 + Spring Boot 2.7.18 |
| pgvector（优先） | PgVectorEmbeddingStore 直接生产使用 |

---

## 七、一句话总结（收尾用）

> 我做的是一个"能用"的 AI 系统，不是 demo：Agent 能真实下单订票，RAG 能答政策问题，GraphRAG 能答关系问题，三套能力共用一套 LangChain4j 框架，每个环节都做了降级和兜底，也踩过数据缺口、实体抽取失败这些真实的坑。

# TODO

> 本文件是 SortRss 的**下一步规划**，按「业务功能 → 工程支撑」分层。
> 业务侧依据 `ai_agents/plan/20261202-产品功能梳理.md`（v5，五轮反馈收敛）拆解，决策编号 D1~D18 标注在任务后，设计细节回看该文档。
> 代码级 TODO/FIXME 清单见 `ai_agents/plan/20261126-todo-inventory.md`（G1/G2/G3 等 ID 沿用该文档）。

## 一、下一步业务规划

优先级：**P0** 阻断可用性 · **P1** 产品核心闭环 · **P2** 体验与对外承诺。
建议按阶段推进，每阶段以「验收」为准，不跨阶段并行铺开。

**本期范围约束**：聚合逻辑放 `common/business`；先 Fever，Google Reader 后置；账号登录/鉴权整套下一期；返回格式统一改造暂缓（D15）。
阶段编号说明：阶段 0 为已完成的止血；阶段 1~5 对应 v5 梳理的「本期 0~4 + 文档对齐」。

### 阶段 0 · 止血：让所有数据风味都能启动（P0，已完成）

现状：`HomeRoute` 是 startDestination 且启动即取 `userRepository()`，而 local / network
两个 flavor 的工厂方法均为 `TODO()`，默认 mock 掩盖了崩溃。

- [x] G1 `NetworkDataContractFactory.userRepository()` 止血版：内存态 `NetworkUserRepository`，工厂返回单例（真联网推迟到阶段 1）
- [x] G2 `LocalDataContractFactory.userRepository()` 止血版：内存态 `LocalUserRepository`，工厂返回单例（本地持久化推迟到阶段 1/3）
- [x] 三个 flavor（mock / local / network）各跑一次启动冒烟，确认不抛 `TODO()`

**验收**：切换 `FLAVOR_DATA` 为三种值，客户端均能进入首页并显示用户态。
已完成（2026-12-02）：三 flavor composer JVM 编译 + JS 分发均通过；Chrome headless 截图确认 local 显示「Hello: 本地用户!」、network 显示「Hello: 网络用户!」。

### 阶段 1 · 接入与凭证：feed 调用产出可复用凭证（P0，已完成实现）

现状：`DataSourceApplicationServiceImpl` + `DataSourceAccessService` 已实现「按 identityKey 查 → 不存在则 verify + 建匿名用户 + DataSource → 已存在则匿名用户校验 + 凭证变更 update」，大半流程现成。缺的是签发系统凭证与透出方式。

- [x] `DataSource` 加 `accessKey: String`（secure random 32B → base64url）字段 + 唯一索引；JPA 唯一索引由 `SqliteUniqueIndexInitializer` 自动发现兜底（D13）
- [x] `DataSourceRepository` 及其实现加 `findByAccessKey`
- [x] `DataSourceAccessService` 接入流程签发 accessKey：新建时生成，已有但为空时补签；不做轮换 / TTL（D13/D14）
- [x] `FeedController` 的 `/feed/fever` 在响应写 `X-Access-Key` header（可选 `X-Data-Source-Id`）；body 保持现有文本输出、不改结构（D15/D17）
- [x] 新增 `GET /feed/current` 按 `X-Access-Key` 定位数据源；凭证不放 URL、不放 body（本期先返回定位结果占位，聚合渲染在阶段 3 接入）
- [x] Google Reader 的 `identityKey` 含 accessToken 的陷阱留 TODO 标注（G3 后置时修：稳定账号标识进 identityKey，token 只作凭证内容）
- [x] 顺带修复既有 bug：`DataSourcePo.connectionDetails` 的 `@Convert` 方向写反（领域对象塞不进 String 字段），导致任何从 DB 读回数据源都崩；conversion 层本就手动转换，移除该注解即可

**验收**：首次调用 `/feed/fever` 响应带 `X-Access-Key`；用该 header 调 `/feed/current` 可定位数据源；原第三方凭证方式仍可用；凭证不进 body/URL。
已完成（2026-12-02）：三模块编译通过；领域单测（签发/补签/不轮换）+ Controller header 单测通过；端到端 curl 验证有效凭证返回数据源 id、无效凭证 422、缺失 header 400；DB 自动建出 access_key 列与唯一索引。未提交。

### 阶段 2 · 同步闭环：按数据源拉取 Fever 并去重入库（P0→P1）

现状：`Article` 只有源端 `guid`，无入库时间与内容指纹；无关键词抽取；`JobAnchor` 是空壳，版本目录未登记调度依赖。

- [x] `Article` 加 `receivedAt: Instant`（入库时间，Digest 窗口依据）与 `fingerprint: String`（**普通索引，非唯一**）（D2/D8）
- [x] `ArticleFingerprintStrategy` 接口 + 默认实现：规范化 link（去 query / 追踪参数、小写、压空白），无 link 用 title+content 前 N 字；FNV-1a 64bit 纯 Kotlin 手写
- [x] `ArticleKeywordExtractor`：简单切词（非字母数字 / CJK 边界 + 中文 2-gram 兜底）+ 纯 KMP 计数；入库时抽一次写 `ArticleKeyword(articleId, keyword, weight, extractorVersion)`（D9）
- [x] `ArticleKeywordRepository.findAllByArticleIds(ids)` 批量查询，避免 N+1
- [x] `SyncDataSourceUseCase`：按数据源读凭证 → `FeverClient.getFeeds/getItems` → 写 Feed / FeedArticle / 订阅 / Article（指纹命中跳过）→ `markSynced()`；单源串行用 Mutex，应用层幂等（放 `common/business`）
- [x] `DataSourceSyncSchedulePolicy.intervalFor(dataSourceId)` 默认 15min；`JobAnchor` 用 Spring `@Scheduled`（1min tick 按源判定到期），无需新调度依赖；`sortrss.sync.enabled` 可关闭
- [x] 打开 `common/business` 的 `commonTest` 依赖，补指纹 / 抽取 / 同步用例单测

**验收**：15min 周期对 Fever 源完成拉取；重复文章跨批次不重复入库；`ArticleKeyword` 有数据；单测全绿。
已完成（2026-12-02）：common/server 全模块编译通过；业务层 3 组单测（指纹 / 关键词 / 同步用例含跨批次去重）+ 领域层 + Controller header 测试全绿；服务端启动建出 `article_keyword` 表、`received_at`/`fingerprint` 列与两个普通索引，证明 Bean 装配完整。未提交。

### 阶段 3 · 聚合：每源一份 Digest 与可插拔排序（P1，已完成实现）

现状：产品名与首页承诺「按你的规则排序与整理」，但 `sortBy/ranking/score` 零匹配，`common/business` 无源文件。

- [x] `Digest` 领域模型：每源一份，dataSourceId + userId（冗余取个人热度）、windowStart/End、策略快照、entries(articleId + 标题快照 + score + reasons)、状态（D1/D18）
- [x] `ArticleRankingStrategy` 接口 + `KeywordRankingStrategy` 默认实现：关键词命中 × 用户热度 + receivedAt 时间衰减，输出可解释 reasons
- [x] `GenerateDigestUseCase` 放 `common/business`：按 receivedAt 取窗口文章 → 批量取 ArticleKeyword → `distinctBy { articleId }` → 排序 → 入库；**不建独立去重策略**（D11）
- [x] `DigestSchedulePolicy.intervalFor(dataSourceId)` 默认 1h，按数据源配置不同周期（D6）
- [x] 结构化 Digest API + `format=rss` 视图（ROME 渲染，HTML content 用 `SyndContentImpl`，勿当纯文本转义）
- [x] `UserKeywordInterestRepository` 提供排序热度输入
- [x] 单测：排序稳定性、reasons 输出、窗口边界

**验收**：1h 按源生成 Digest；同窗口同输入排序稳定且带依据；RSS 视图可解析；无重复文章。
已完成（2026-12-02）：domain/business/application/infrastructure/adaptor 全编译通过；business 两组新单测（排序稳定性 & reasons、生成用例窗口边界 & 去重）+ 原有测试全绿；端到端（Fever mock + 真 Spring Boot）验证 `/feed/current` RSS（application/rss+xml）与 JSON（application/json）视图，digest=1 行 keyword@1.0、entries=3。未提交。

### 阶段 4 · 阅读与反馈：文章封装 + 埋点判读完（P1→P2，服务端闭环已完成）

现状：`UserArticleState` 只有 read 三态与 starred，无打开 / 停留 / 读完字段；无文章详情 API 与埋点端点。

- [x] `UserArticleState` 扩展 openedAt / dwellMs / scrollDepth / readCompleted；新增 `ReadingEvent` 模型与仓储（幂等键 sessionId+seq）
- [x] 文章封装接口：原文 + 收藏切换 + 文末原文链接；AI 摘要后置（`ArticleAiSummary` 独立存储，**不覆盖** `Article.summary`）（D10）
- [x] 服务端 OPEN 埋点：详情接口被调用时直接记录，**不依赖 JS**
- [x] 阅读事件上报接口 + 幂等键 (sessionId + seq)；TIMEOUT 事件类型预留（客户端离线队列 / 心跳调度属下期客户端工作）
- [x] 置信判定：预估时长 = max(字数 / 400 字每分钟, 20s)，心跳 15s，TIMEOUT 30min；HIGH 读完 = dwell ≥ 预估 × 0.6 且 scroll ≥ 0.85 且至少 1 次心跳
- [x] 热度更新：OPEN +1，HIGH 读完额外 +3；**只有 HIGH** 更新 `UserKeywordInterest`（D16）

**验收**：打开文章产生 OPEN；满足 HIGH 条件时关键词热度上升并影响下次 Digest 排序；埋点失效时不会误加热度。
已完成（2026-12-02）：领域层 ReadingEvent + ReadingCompletionPolicy（纯规则）；business RecordReadingEventUseCase（幂等 → 状态合并 → 置信 → HIGH 加热度）；`UserArticleState` 扩展 4 字段 + JPA；`ArticleApi` 新增 GET 详情 / POST 事件 / POST 收藏三端点；`ArticleApplicationService` 填充；3 组业务单测全绿。端到端验证：详情 OPEN → 心跳+滚动 HIGH → 重复事件幂等拒绝 → 收藏 → 20 关键词热度各 +4、状态位全部置位。未提交。
**本期未做（客户端侧）**：客户端心跳定时器 / 滚动监听 / 离线队列目前无 HTTP 调用链路（network flavor 是内存占位），属下一期。服务端埋点端点已就绪可直接对接。

### 阶段 5 · 文档与对外承诺对齐（P2，已完成）

现状：`installation.md` 仍是 `To install do...`、`history.md` 仍是 2017 占位，首页已承诺的能力未落到使用文档。

- [x] 编写安装文档：Web / Windows / Android / 服务端（jar + Docker）四类形态
- [x] 编写功能文档：数据源接入（含 X-Access-Key 用法）、同步与聚合周期、排序规则、阅读埋点（与阶段 1~4 实现同步）
- [x] 更新版本记录，替换占位内容
- [x] 文档纳入 MkDocs `nav`（新增页面需同步 `mkdocs.yml`）

**验收**：新用户仅凭对外文档可完成「部署 → 接入数据源 → 看到排序后的订阅 → 阅读全文」全流程。
已完成（2026-12-02）：`docs/src/doc/docs/guide/installation.md`（四类形态 + 配置项 + 验证命令）、`guide/features.md`（接入凭证 / 同步 / 聚合排序 / RSS+JSON 视图 / 阅读详情收藏 / 埋点判读完）、`about/history.md`（替换 2017 占位）、`mkdocs.yml` nav 与 `index.md` 链接；`gradlew :docs:mkdocsBuild` 通过。未提交。

### 下一期 Backlog（本期不做）

- [ ] 账号登录 / 鉴权整套：JWT + 刷新令牌 + RBAC、身份注入、客户端安全存储（D4）
- [ ] AI 摘要 / AI 语义去重 / AI 排序（策略接口已留好，不动签名）
- [ ] G3 Google Reader 数据源（含 identityKey 修正与 WireMock 覆盖）
- [ ] 返回格式统一（D15 暂缓项，如届时仍有需要）
- [ ] 凭证过期 / 轮换（D14 暂缓项）

---

## 二、工程支撑待办

> 2026-11-30 复核：原列表中「docs 编译为 html / home 首页 / 组合 build+push /
> 多平台 release / getEnvString」等已落地，移出清单；以下为仍未完成项。

### 配置与镜像源

- [ ] 提取「是否用镜像源」判断方法；CI 环境变量改为开关式，并同时兼容普通环境变量（`FLAVOR_DATA` 等）
- [ ] Docker 镜像描述（label）补充
- [ ] Docker 任务对外命名收敛为直观入口（build / build latest / build list / build latest list，push 系列按需），并决定 push 是否暴露

### CI 与构建

- [ ] GitHub Actions 缓存补全（当前仅 pip 缓存）
- [ ] 各模块任务与产物相对路径枚举化管理，统一用 `layout.buildDirectory.dir(...)` 获取，避免硬编码
- [ ] 尝试开启 `org.gradle.parallel`，验证多模块构建稳定性
- [ ] 引入 `gradlew check` 的 push / PR 流水线（当前缺失）
- [ ] 依赖冲突 / 未使用检查：清理 `libs.versions.toml` 中的 `"0"` 占位，明确是否启用检查插件（见 `docs/dev/versioning.md`）

### 首页与发布

- [ ] 支持可选添加备案信息（`home` 首页，面向国内部署）

# 功能说明

SortRss 的闭环是：**接入数据源 → 后台按源同步 → 周期生成排序后的聚合信息 → 阅读原文 → 阅读反馈反哺排序**。

## 1. 接入数据源与系统凭证

本期支持 Fever API 数据源（Google Reader 风格数据源规划中）。

```bash
curl -i "http://localhost/feed/fever?endpoint=<完整 API 地址>&username=<用户名>&password=<API Key>"
```

- `endpoint` 是 Fever 的完整 API 地址，例如 `https://reader.example.com/fever/api.php`。
- 首次接入会自动创建匿名用户与数据源，并签发一把**系统凭证** `accessKey`。
- 凭证只出现在响应头 `X-Access-Key`（另有 `X-Data-Source-Id`），**不写入 body、不放 URL**。
- 凭证挂在该数据源上；同一用户的多个数据源各有独立凭证。再次接入同一源不会轮换凭证。

## 2. 后台同步

- 服务端按数据源拉取 Fever 的订阅源与文章，默认每 **15 分钟**扫描一次到期源。
- 文章按**内容指纹**跨批次去重：同一篇重复出现不会重复入库，也不会重复进入聚合窗口。
- 文章入库时抽取一次关键词（ASCII 词 + 中文 2-gram，KMP 计数）并保存，避免每次聚合重算。
- 相关开关见[安装文档](installation.md)的 `sortrss.sync.*` 配置项。

## 3. 聚合 Digest 与排序

- 服务端按数据源生成 Digest，默认每 **1 小时**一次；聚合周期可按数据源配置。
- 聚合窗口按文章的**入库时间**计算（`receivedAt`），不是原文发布时间。
- 每条 Digest 记录数据源 ID、用户 ID、窗口起止、排序策略名与版本、每条文章的分数与排序理由。
- 本期默认排序策略是**关键词排序**：文章关键词权重 × 用户关键词热度，再乘以时间衰减（越接近窗口末端分越高）。排序结果带可解释理由。未来可替换为 AI 排序，接口不变。
- 空窗口不生成 Digest，下一个周期会重试，避免首轮启动时同步未完成产生空聚合。

## 4. 获取聚合信息

凭系统凭证调用：

```bash
# RSS 视图（默认）
curl -H "X-Access-Key: <凭证>" http://localhost/feed/current

# JSON 视图（结构化 Digest）
curl -H "X-Access-Key: <凭证>" "http://localhost/feed/current?format=json"
```

- RSS 只是 Digest 的一种视图，JSON 是结构化出口。二者内容来自同一份 Digest。
- RSS 中每条文章以 HTML 片段承载标题、排序理由和「阅读原文」链接。
- 凭证无效或缺失时返回错误；凭证不会出现在响应体或 URL 中。

## 5. 阅读原文与收藏

```bash
# 文章详情（调用即记录 OPEN 埋点）
curl -H "X-Access-Key: <凭证>" http://localhost/api/articles/<文章ID>

# 收藏 / 取消收藏（切换）
curl -X POST -H "X-Access-Key: <凭证>" http://localhost/api/articles/<文章ID>/star
```

详情接口返回原文标题、作者、摘要、正文、原文链接与收藏 / 读完状态。文末可放原文链接；AI 摘要后续会以独立存储提供，不覆盖原文内容。

## 6. 阅读反馈与排序反哺

```bash
curl -X POST -H "X-Access-Key: <凭证>" -H "Content-Type: application/json" \
  -d '{"sessionId":"<会话ID>","seq":1,"type":"HEARTBEAT","dwellDeltaMs":20000,"scrollDepth":0.0}' \
  http://localhost/api/articles/<文章ID>/events
```

- 事件类型：`OPEN`（服务端自动记录）、`HEARTBEAT`、`SCROLL`、`CLOSE`、`TIMEOUT`。
- 每个事件用 `sessionId + seq` 做幂等键，重复上报不会重复累计。
- 读完判定：预估时长 = max(字数 / 400 字每分钟, 20 秒)；停留 ≥ 预估×0.6、滚动 ≥ 0.85、且至少一次心跳，判为 **HIGH**。
- **只有 HIGH** 会更新用户关键词热度（打开 +1，读完额外 +3），进而影响下一次 Digest 排序。埋点失效不会产生误加热度。

> 说明：服务端埋点接口已就绪；客户端侧的心跳定时器、滚动监听与离线队列尚未接入（本期无登录鉴权，身份由系统凭证定位）。

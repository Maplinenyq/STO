# STO · AI 数字虚拟教师在线教学平台

> 本科毕业设计《AI 数字虚拟教师在线教学平台的设计与实现》
>
> **核心理念：以课件为知识边界** —— AI 生成或导入课件 → 解析分块并建立索引 → RAG 约束问答 → Live2D 数字虚拟教师播报。所有回答必须落在本课课件的范围内，不编造课件之外的内容。

## 功能特性

- **智能备课**：对话式了解学生背景（学习阶段、掌握程度），据此生成课程大纲与整套幻灯片；AI 助教「阿优」按场景切换引导话术。
- **课件管理**：PPT/PDF 导入、AI 生成、预览、收藏、文件夹、置顶、重命名、搜索与推荐。
- **课堂编辑**：逐页卡片式编辑 / 删除 / 新增「与当前页相关」的页面，改完自动增量渲染并异步重建索引。
- **智能授课**：编辑模式 ↔ 上课模式切换，Live2D 数字教师形象、课件翻页、语音输入（Paraformer ASR）。
- **答疑与检索**：Elasticsearch `dense_vector` + HNSW kNN 向量检索 + BM25 关键词检索，返回带页码的课件片段；SSE 流式输出。
- **课堂工具调用**：模型自主决定翻页（`viewNextPage` / `viewPreviousPage`）或检索课件（`searchCourseware`），翻页实时同步到前端页面。
- **多语言 / 深色主题**：中文 / English / 日本語三语切换，Element Plus 组件文案同步；前端通过 `Accept-Language` 把选中语言传给后端，AI 回答、课件大纲与错误提示随之切换语言；完整 `prefers-reduced-motion` 适配。

## 技术栈

| 层 | 技术 |
|---|---|
| 前端 | Vue 3.5、Vite 6、Vue Router 4、Pinia 2、Element Plus、vue-i18n、GSAP、PixiJS + pixi-live2d-display |
| 后端 | Spring Boot 3.4.5 / Java 17、Spring Security + JWT、MyBatis-Plus、Spring AI Alibaba (DashScope) |
| 数据 | MySQL 8（业务数据）、MongoDB 7（对话记忆 / 原文 / 分块归档）、Redis 7 + Redisson、Elasticsearch 8.15.3 |
| 消息 / 调度 | RabbitMQ 3.13（课件解析、异步 reindex）、XXL-JOB 2.4.2（当前未启用） |
| 文档处理 | Apache POI、PDFBox、LibreOffice（课件转图渲染） |
| 模型 | qwen-plus / qwen-max、text-embedding-v3（1024 维）、paraformer-realtime-v2 |
| 部署 | Nginx（静态托管 + `/api/` 反向代理）、Docker Compose（中间件）、Windows PowerShell 启动脚本 |

## 系统架构

```mermaid
flowchart LR
    U[浏览器] -->|HTTP :80| NG[Nginx]
    NG -->|静态资源| DIST[Code/Front/dist]
    NG -->|/api/ 反向代理 · SSE| BE[Spring Boot :8081]
    BE --> MY[(MySQL)]
    BE --> RD[(Redis)]
    BE --> MQ[RabbitMQ]
    MQ --> PC[CoursewareParseConsumer]
    PC --> MG[(MongoDB 归档)]
    PC --> ES[(Elasticsearch)]
    BE -->|kNN + BM25| ES
    BE -->|Chat / Embedding / ASR| DS[DashScope]
    BE --> MG
```

**数据职责**：MySQL 存业务实体；MongoDB 是 source of truth（`ChatMessageDoc` 多轮记忆、`CoursewareTextDoc` 原文、`ChunkDocument` 分块归档，用于索引回填）；Elasticsearch 是**唯一检索源**（`dense_vector` HNSW + BM25）；Redis 做缓存与分布式锁；RabbitMQ 承载解析与单页改动后的异步重建索引。

## 目录结构

```
Graduation Project/
├── Code/
│   ├── Front/                 # Vue 3 前端
│   │   ├── src/views/         # Home / Login / CourseList / TeacherList / Classroom
│   │   ├── src/components/classroom/   # 课堂页 7 个子组件
│   │   ├── src/i18n/          # 中英文案
│   │   ├── nginx/nginx.conf   # Nginx 配置（入库版本）
│   │   └── dist/              # 构建产物（不入库）
│   └── Back/                  # Spring Boot 后端
│       ├── src/main/java/com/sto/module/   # auth / chat / course / courseware / knowledge / speech / teacher / user
│       ├── src/main/resources/prompts/      # 场景提示词模板（*-skill.md）
│       ├── src/test/resources/rag-eval.csv  # 23 题 RAG 评测集
│       ├── docker/mysql/init/  # 建表脚本
│       ├── docker-compose.yml  # 中间件编排
│       └── config/local.yml    # 本地私密配置（不入库）
├── scripts/                   # start-all.ps1 / stop-ports.ps1 / start.bat / stop.bat
├── Nginx/                     # Nginx Windows 运行时（不入库，需自行放置）
├── Class/                     # 课件导入源目录（不入库）
├── Document/                   # 开题报告、答辩 PPT、原型图等资料
└── logs/                      # 启动日志（不入库）
```

## 快速开始

> 完整分步教程（含一键部署、跨平台手动部署、配置速查与故障排查）见 [DEPLOY.md](DEPLOY.md)；这里是最简概览。

### 环境要求

- Windows 10/11 + PowerShell（启动脚本为 `.ps1` / `.bat`）
- JDK 17、Node.js ≥ 18、Docker Desktop
- **Nginx for Windows**：解压到项目根目录的 `Nginx/`，使 `Nginx/nginx.exe` 可用（该目录被 `.gitignore` 排除，clone 后需自行放置）
- LibreOffice（可选）：课件 PPT/PDF 转图片渲染需要 `soffice`，未安装时可用系统 PATH 中的版本

### 启动 / 关闭

```bat
scripts\start.bat          :: 一键启动（默认自动打开浏览器）
scripts\start.bat -ForceBuild   :: 强制重新构建前后端
scripts\start.bat -NoBrowser    :: 不自动打开浏览器
scripts\stop.bat           :: 全量关闭：前后端 + 中间件 + Docker Desktop
```

启动脚本依次执行：环境检查 → 端口检查 → 前端构建（源码有变化或 `-ForceBuild` 时） → 启动 Nginx → 拉起 Docker Desktop 并等待引擎就绪（最长 150 s）→ `docker compose up -d` 启动中间件 → 打包并以后台 `java -jar` 启动后端。它会按源码时间戳判断是否需要重新构建，所以**改完前端源码后需要重跑启动器或手动 `npm run build`；运行中没有热更新**。

### 访问地址与端口

| 地址 | 说明 |
|---|---|
| http://localhost/ | 前端（Nginx :80） |
| http://localhost:8081/swagger-ui.html | 后端接口文档 |
| http://localhost:15672 | RabbitMQ 管理台 |
| http://localhost:8088/xxl-job-admin | XXL-JOB 管理台 |
| http://localhost:5173 | Vite dev server（仅开发时） |

| 端口 | 服务 |
|---|---|
| 80 / 8081 | Nginx / Spring Boot |
| 3307 → 3306 | MySQL（宿主机映射 → 容器内） |
| 6379 / 5672 / 9200 / 27017 | Redis / RabbitMQ / Elasticsearch / MongoDB |

> 本机 3306 若已被 MySQL 服务占用，容器 MySQL 固定映射到 **3307**，启动脚本会为宿主机后端注入 `MYSQL_PORT=3307`。

## 配置说明

1. **DashScope API Key（必填）**：在 `Code/Back/config/local.yml` 写入（该目录不入库）：
   ```yaml
   spring:
     ai:
       dashscope:
         api-key: 你的-key
   ```
   也可以设置环境变量 `DASHSCOPE_API_KEY`。未配置时 AI 生成、向量化与问答不可用。
2. **容器参数**：复制 `Code/Back/.env.example` 为 `Code/Back/.env` 后按需修改（数据库账号、映射端口、`ES_JAVA_OPTS`、`JWT_SECRET` 等）。
3. **后端常用环境变量**：`MYSQL_HOST/PORT/USER/PASSWORD`、`ES_HOST/PORT`、`MONGO_HOST/PORT`、`REDIS_HOST/PORT`、`RABBITMQ_*`、`STORAGE_ROOT`、`COURSEWARE_IMPORT_DIR`、`VECTOR_ENGINE`（`es` 默认 / `mongo` 回滚）、`VECTOR_NUM_CANDIDATES`、`CHUNK_INDEX_BACKFILL`、`XXL_JOB_ENABLED`。
4. **课件导入**：把 PPT/PDF 放进根目录 `Class/`，`sto.courseware.auto-import` 默认开启，启动时自动导入到默认课程。

> `application.yml` 中带 `${...}` 的默认值仅用于本地开发，生产环境请通过环境变量覆盖，不要把密钥写进仓库。

## 核心实现

### 课件解析与索引

上传/生成课件 → `DocumentParserRouter` 按类型选 POI / PDFBox 解析 → `ChunkingService` 分块 → DashScope `text-embedding-v3` 向量化 → 写入 MongoDB 归档 + Elasticsearch 切片索引 → 状态置为 READY。解析过程由 RabbitMQ 异步消费（含死信队列），前端轮询等待；`ChunkIndexBackfill` 在索引缺少带向量文档时从 MongoDB 回填，`ElasticsearchIndexInitializer` 幂等补齐 `dense_vector` mapping，避免手动删索引重建。

### RAG 检索

`RetrievalService` 走 ES：kNN（`cosine` 相似度，HNSW `m=16 / ef_construction=100`，`numCandidates` 默认 100）与 BM25 关键词检索做 RRF 融合，按 `courseId` 过滤；原始余弦阈值会自动换算成 ES `_score` 阈值。检索片段拼进 `qa-system-skill.md` 模板作为 system prompt，回答需标注页码。`VECTOR_ENGINE=mongo` 可切回旧版应用层余弦扫描做对照。

### 课堂 Tool Calling

`ClassroomTeachingTools` 以 Spring AI `@Tool` 暴露三个方法，由模型自行决定调用时机；`ClassroomToolSession` 通过 `ToolContext` 记录页码与调用次数，翻页时以 SSE `page` 事件推给前端，`stats` 事件回传调用统计。注意项目里「技能」一词有两层含义：`prompts/*-skill.md` 是**按场景注入的系统提示词模板**（模型不可选、不产生 tool call），而 `@Tool` 方法才是**可被模型调用的工具**。

### 语义版式模板

课件生成时强模型除了内容，还会从模板目录里选择一个 `layout`；`SlideTemplateRegistry` 维护模板 id、适用页类型、块数与代码约束，生成提示词中的版式目录也由它导出，`PptxSlideWriter` 按 id 分派渲染，做到「模型选版式、代码控视觉」。目前提供左右对比（`concept-compare`）、步骤流程（`process-steps`）、代码聚焦（`code-focus`）、数据卡片（`stats-cards`）、总结清单（`summary-takeaways`）五套语义版式；不满足约束或旧数据没有 `layout` 时自动回退到通用卡片版式。`layout` 随 `deck.json` 持久化，单页编辑保留原版式，新增页重新选择。

生成后还会做一次内容质检：如果发现页面 block 的 detail 过短或 bullets 缺失（尤其是 `code-focus` 页只写了代码没有讲解），会把这几页交回模型补全一次，保持 kind / layout / block 数量与代码不变；补全失败则保留原大纲。

课件背景使用预置设计图：`SlideBackgroundProvider` 按「主题 × 封面/内容」从 `src/main/resources/backgrounds/` 读取 1920×1080 背景图（当前 6 套主题各 2 张，共 12 张）；缺图时回退到 `PptxSlideWriter.renderBackground()` 的 Java2D 底纹。背景图由 `scripts/backgrounds/generate_backgrounds.py`（Pillow + numpy）离线生成，含柔和渐变、角落光斑、同心弧线、底部缓波流线与低对比点阵/斜纹纹理，可按脚本调整参数，或直接用设计稿替换同名文件；运行时只读取图片，不依赖 Python。

### 主题明暗

AI 生成课件时，前端把当前用户选择的明暗主题（`useTheme().isDark`，`light` / `dark` / 跟随系统解析后的结果）通过 `preferDark` 传给后端；`PptxSlideWriter` 在新课件没有历史 `layout.json` 时只会在对应明暗家族（3 套淡色 / 3 套深色）里挑选，单页编辑与重新渲染继续沿用 `layout.json` 中已保存的主题。不按课程主题关键词推断明暗，也不提供风格来源选择器。

封面/章节页如果模型漏写 `imagePrompt`，后端会自动补英文通用配图提示词，保证每个大章节都有插画；万相生成失败仍按原逻辑降级为纯排版。

课件卡片展示标题：生成课件时模型额外产出只用于管理页卡片的短标题 `cardTitle`（6-12 字）和 `cardSubtitle`（不超过 16 字）；`Courseware` 响应会带上非落库字段 `aiTitle` / `aiSubtitle`（优先取这两个字段，旧数据缺少时回退封面页标题与顶层 subtitle），前端统一显示为 `《短标题》短副标题`，不改动 PPT 内课程标题、封面标题与章节标题；导入课件没有 `deck.json` 时仍显示去掉扩展名的文件名。用户重命名课件时同步更新 `deck.json` 的封面标题、顶层标题与 `cardTitle`。

### 单页操作优化

课堂页的编辑 / 删除 / 新增走 `SlideRenderService.renderIncremental()`：删除零渲染（仅重命名图片文件）、编辑仅覆盖单页、新增右移后仅渲染新页；删除在前端做乐观更新，新增先跳到目标页展示骨架，单页改动 READY 后由 MQ 异步 reindex（文本解析、分块、向量化、清旧切片、ES 索引），不阻塞交互、不重渲染整本课件。

### 课堂流程编排（第一版）

课堂页下方的讲稿占位已替换为可视化讲课流程：每一页对应一个讲解段，包含「聚光」和「讲稿」两个节点，讲稿直接取 `deck.json` 中该页的 `note`（为空时用 blocks / points 兜底）。流程 JSON 存在课件目录的 `lecture.json`，`GET /api/coursewares/{id}/lecture` 只读取已解析结果；学生在对话里回复阿优「开始解析课件」后，后端通过 SSE `parse` 事件通知前端调用 `POST /api/coursewares/{id}/lecture/prepare` 才开始构建流程，解析前流程面板显示等待提示，不提前生成。页级编辑、新增或删除后旧流程失效，待下一次解析按最新 `deck.json` 重建。第一版不接真实 TTS，语音节点统一标记 `voiceStatus=none` 并显示「未配音」，点击节点只跳转到对应页，当前页对应的流程组会自动高亮并滚动到可视区；编辑模式的「讲课流程」和上课模式 PPT 下方都使用同一个 `LectureFlow` 组件。开场白由当前教师的本地化开场白动态插在最前，不写入课件流程数据。下方流程面板高度由 208px 调整为 220px，给卡片底部与横向滚动条留出间距，避免滚动条压住卡片。

### 课堂会话与课件绑定

`PrepConversationService` 在 Redis 里维护「课件 → 归属会话」索引（`sto:prep:courseware-owner:{coursewareId}`）；历史数据没有索引时，会按会话更新时间补找并校验会话是否仍绑定该课件。课堂生成只覆盖**本会话独占的 AI 课件**：必须存在 `deck.json` 且课件归属当前会话；否则新建课件并绑定到当前会话，避免两个历史对话互相覆盖，也避免导入课件在「解析」时被 AI 生成内容替换。会话换绑或删除时会同步释放旧课件归属；Redis 会话元信息里的 `coursewareId` 仍是「一个会话只有一个课件」的唯一来源。预览弹窗通过 `GET /api/coursewares/{id}/prep-status` 获取 `parsed` 与当前用户可恢复的所属会话：已 `READY` 的课件在按钮左侧显示「已解析」，点击按钮时若课件属于当前用户的某个会话，直接回到该会话加载对应课件，不再新建对话；关联课件已被删除的历史会话会给出明确提示。

### 前端动效

编辑 ↔ 上课两个视图、编辑课件 ↔ 讲课流程切换统一 `0.45s cubic-bezier(0.4, 0, 0.2, 1)` 对向水平滑动（位移 ±56px，跟随滑块方向），课件卡片切换 `slide-fade` 左右滑动，消息级微动效 0.28s；`prefers-reduced-motion` 下全部禁用。

## 开发调试

```bash
# 前端：开发模式（热更新）
cd Code/Front && npm install && npm run dev      # http://localhost:5173

# 前端：生产构建（不清空 dist，避免误删）
cd Code/Front && npx vite build --emptyOutDir false

# 后端：单元测试（离线即可）
cd Code/Back && ./mvnw -o -q test

# 后端：打包
cd Code/Back && ./mvnw -DskipTests package

# RAG 检索评测（需中间件与 DashScope Key，输出 target/rag-eval-result.txt）
cd Code/Back && ./mvnw -Dtest=RetrievalEvalTest -Drag.eval=true test
```

评测集 `rag-eval.csv` 含 23 道标注了目标页码的题目，指标为 hit@5 与 MRR；检索改造前后各跑一次即可量化收益。

### 主要接口

| 模块 | 路径 |
|---|---|
| 认证 | `/api/auth/login`、`/register`、`/me`、`/profile` |
| 对话 | `/api/chat/stream`（SSE）、`/prep/stream`、`/help`、`/prep/conversations` |
| 课程 / 教师 | `/api/courses`、`/api/teachers` |
| 课件 | `/api/coursewares`（上传 / 生成 / 列表 / 收藏 / 文件夹 / 搜索） |
| 单页 | `/api/coursewares/{id}/slides/{pageNo}` 的 `edit` / `insert` / `DELETE` |
| 课堂流程 | `GET /api/coursewares/{id}/lecture`（读取）、`POST /api/coursewares/{id}/lecture/prepare`（确认解析后构建） |
| 预览状态 | `/api/coursewares/{id}/prep-status`（是否已解析 + 所属课堂会话） |
| 语音 | `/api/speech/transcribe` |

完整接口见 Swagger UI。

## 已知边界与后续规划

- 课堂流程第一版只做流程可视化与跳页：按页生成（每页一个聚光节点 + 一个讲稿节点，首组为教师开场白），不接 TTS、不做元素级聚光，也不支持拖拽增删节点；导入的 PPTX/PDF 若没有 `deck.json` / `outline.json` 会显示空流程。
- 历史遗留会话中，指向已删除课件的绑定无法自动恢复（进入时提示「关联课件已不存在」）；历史上已经共用同一份课件的多条会话不会自动拆分，但之后在非归属会话中重新生成会新建自己的课件，不再覆盖原课件。
- `CoursewareTextDoc` 原文接口（`GET /api/coursewares/{id}/text`）预留给后续「课堂解析给数字人念」。
- XXL-JOB 依赖与容器已就绪，`application.yml` 默认 `xxl.job.enabled=false`（一键启动脚本会注入 `true` 以注册执行器），但当前无 `@XxlJob` handler，预留给「学期解析」定时任务。
- RAG 阶段 2（DashScope rerank）、阶段 3 原文补读路径 / TTS 播报尚未实现。
- `ClassChatPanel.vue` 保留未删，作为将来「和教师互动」的复用基础。

## 文档

`Document/` 下含开题报告、开题答辩 PPT、聊天原型图等毕设资料。

---

作者：宁永前 · 本科毕业设计项目

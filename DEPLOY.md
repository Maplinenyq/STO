# STO 快速部署教程

从零把「AI 数字虚拟教师在线教学平台」跑起来。面向需要复现或接手项目的同学 / 导师，按自己的环境选一种方式即可，**推荐方式一（Windows 一键脚本）**。

> 项目概览、技术栈与架构见 [README.md](README.md)。

## 0. 选哪种方式

| 你的环境 | 用哪种 |
|---|---|
| Windows + Docker Desktop | **方式一**：双击 `scripts\start.bat` |
| Windows + 其他 Docker 引擎（WSL2 内 Docker Engine、Rancher Desktop、Podman 等） | **方式一**同样可用：脚本只要求 `docker ps` 能通，不关心引擎由谁提供 |
| Linux / macOS | **方式二**：手动启动（前端用 Vite dev，不需要 Nginx） |
| 完全没有 Docker | 先安装 Docker；或用外部已有的 MySQL/Redis/MQ/ES/Mongo，通过 `*_HOST` 环境变量指向它们 |

## 前置清单

| 依赖 | 说明 |
|---|---|
| JDK 17 | 后端打包与运行；方式一会由脚本自动探测 |
| Node.js ≥ 18 | 前端构建 / dev server |
| Docker 引擎 + `docker compose` 插件 | 6 个中间件 |
| DashScope API Key | **必填**，AI 生成、向量化、问答、ASR 都依赖它 |
| Nginx for Windows | **仅方式一需要**，且不在仓库里，见下方步骤 2 |
| LibreOffice | 可选，PPT/PDF 转图片渲染需要 `soffice`；Windows 版脚本会自动探测安装路径 |

## 方式一 · Windows 一键部署

### 1. 拉取代码

```bat
git clone https://github.com/Maplinenyq/STO.git
cd STO
```

### 2. 放置 Nginx（clone 后必做）

`Nginx/` 目录被 `.gitignore` 排除，仓库里只有配置模板 `Code/Front/nginx/`，**不会自动复制**：

1. 下载 [nginx for Windows](https://nginx.org/en/download.html) 的 zip，解压到项目根目录，目录名改成 `Nginx`，保证存在 `Nginx\nginx.exe`、`Nginx\conf\`、`Nginx\logs\`。
2. 用仓库里的配置覆盖默认配置：
   ```bat
   copy Code\Front\nginx\nginx.conf Nginx\conf\nginx.conf
   copy Code\Front\nginx\mime.types Nginx\conf\mime.types
   ```
   这一步不能省——默认 nginx.conf 的 `root` 不是 `dist`，也没有 `/api/` 反向代理和 SSE 的 `proxy_buffering off`，缺了会看到 Nginx 欢迎页或接口 404。

### 3. 配置密钥

新建 `Code/Back/config/local.yml`（该目录不入库）：

```yaml
spring:
  ai:
    dashscope:
      api-key: 你的 DashScope API Key
```

也可以设置环境变量 `DASHSCOPE_API_KEY`。

容器参数按需修改：复制 `Code/Back/.env.example` 为 `Code/Back/.env`。默认已把容器 MySQL 映射到宿主机 **3307**（避开常见的本机 MySQL 3306 占用），一般不用改。

### 4. 启动

```bat
scripts\start.bat
```

可选参数：

| 命令 | 作用 |
|---|---|
| `scripts\start.bat -ForceBuild` | 强制重新构建前后端（源码有变化时脚本本来也会自动判断） |
| `scripts\start.bat -NoBrowser` | 不自动打开浏览器 |

脚本依次完成：环境检查 → 端口检查 → 前端构建 → 启动 Nginx → 检查 Docker daemon（不通则自动拉起 Docker Desktop 并等最多 150 s）→ `docker compose up -d` 启动 6 个中间件并等健康检查 → 打包后端并以 `java -jar` 后台启动。

**首次启动会拉取镜像，可能要几分钟；之后是秒级恢复。**

### 5. 访问

| 地址 | 用途 |
|---|---|
| http://localhost/ | 前端 |
| http://localhost:8081/swagger-ui.html | 后端接口文档 |
| http://localhost:15672 | RabbitMQ 管理台 |
| http://localhost:8088/xxl-job-admin | XXL-JOB 管理台 |

### 6. 关闭 / 重启

```bat
scripts\stop.bat          :: 全量关闭：前端 + 后端 + 中间件 + Docker Desktop
scripts\stop.bat 80       :: 只关 80 端口，中间件保持运行
```

`docker compose stop` **只停容器不删数据卷**，下次启动数据仍在；只有 `docker compose down -v` 才会清空（别误用）。

> **没有热更新**：运行中的前端是 Nginx 托管的 `dist` 静态产物。改完前端源码要重跑启动器，或在 `Code/Front` 下手动 `npm run build`；改完后端源码要重新 `mvnw -DskipTests package` 并重启 8081。`assets/` 是 30 天强缓存，排查时按 Ctrl+F5。

## 方式二 · 跨平台手动部署（Linux / macOS / 非 Docker Desktop）

`start-all.ps1` 是 Windows 脚本（`nginx.exe`、`java.exe`、`mvnw.cmd`、netstat 等），非 Windows 请按下面走。**前端不需要 Nginx**：`vite.config.js` 已配置 `/api` → `http://localhost:8081` 代理，SSE 可直接透传。

### 1. 启动中间件

```bash
git clone https://github.com/Maplinenyq/STO.git
cd STO/Code/Back

cp .env.example .env                 # 按需改端口、账号
mkdir -p config
cat > config/local.yml <<'EOF'
spring:
  ai:
    dashscope:
      api-key: 你的 DashScope API Key
EOF

docker compose up -d mysql redis rabbitmq elasticsearch mongo xxl-job-admin
docker compose ps                    # 等 6 个都 healthy
```

> 国内网络若拉取卡住，尤其 `docker.elastic.co/elasticsearch/elasticsearch:8.15.3`（不是 Docker Hub 源，部分加速器不覆盖），先在 Docker 的 `registry-mirrors` 配置镜像加速，或手动 `docker pull` 该镜像后再 `up -d`。

### 2. 启动后端

```bash
cd STO/Code/Back
./mvnw -DskipTests package

# MYSQL_PORT 要与 .env 的 MYSQL_PORT_HOST 一致（默认 3307）
MYSQL_PORT=3307 java -jar target/sto-backend-0.0.1-SNAPSHOT.jar
```

若 `.env` 里把 `MYSQL_PORT_HOST` 改成了 3306，就直接用 `application.yml` 默认值，不必设 `MYSQL_PORT`。其他组件默认连 `localhost`，一般无需额外配置。可选环境变量：

```bash
COURSEWARE_IMPORT_DIR=/绝对路径/STO/Class   # 课件自动导入目录，默认 ./Class（相对运行目录）
STORAGE_ROOT=./data/uploads
VECTOR_ENGINE=es                             # mongo 可切回旧版余弦扫描做对照
```

> `docker-compose.yml` 里还有一个 `backend` 服务（`Dockerfile` 已备好，容器间 host 都配好了），可以 `docker compose up -d backend` 代替本机 Java 进程，省掉 JDK。但**与上面的 `java -jar` 二选一**，同时开会抢 8081。一键脚本默认走宿主机 Java，并会先 `stop backend`。

### 3. 启动前端

```bash
cd STO/Code/Front
npm install
npm run dev        # http://localhost:5173
```

需要生产构建时：

```bash
npm run build      # 产物 Code/Front/dist
```

用任意静态服务器托管 `dist` 并把 `/api/` 反代到 8081 即可。`Code/Front/nginx/nginx.conf` 可作参考，但它的 `root ../Code/Front/dist` 是相对 Nginx prefix 的 Windows 布局，Linux 上要改成绝对路径；自建反代记得保留 SSE 所需的 `proxy_buffering off` 与 600 s 超时。

### 4. 关闭

```bash
cd STO/Code/Back && docker compose stop     # 只停容器，数据卷保留
# 结束前端 dev server 与后端 java 进程
```

## 配置速查

| 环境变量 | 默认值 | 说明 |
|---|---|---|
| `DASHSCOPE_API_KEY` | `sk-not-configured` | 或在 `config/local.yml` 配置 |
| `MYSQL_HOST` / `MYSQL_PORT` | `localhost` / `3306` | 一键脚本注入 `3307` |
| `ES_HOST` / `ES_PORT` | `localhost` / `9200` | |
| `MONGO_HOST` / `MONGO_PORT` | `localhost` / `27017` | |
| `REDIS_HOST` / `REDIS_PORT` | `localhost` / `6379` | |
| `RABBITMQ_HOST` / `RABBITMQ_PORT` | `localhost` / `5672` | |
| `STORAGE_ROOT` | `./data/uploads` | 上传文件根目录 |
| `COURSEWARE_IMPORT_DIR` | `./Class` | 放 PPT/PDF，`auto-import` 默认开启 |
| `VECTOR_ENGINE` | `es` | `mongo` 为旧版回滚实现 |
| `CHUNK_INDEX_BACKFILL` | `true` | ES 无带向量文档时从 MongoDB 回填 |
| `XXL_JOB_ENABLED` | `false` | 一键脚本注入 `true` 注册执行器，当前无 handler |

端口：80 前端 / 8081 后端 / 3307→3306 MySQL / 6379 Redis / 5672·15672 RabbitMQ / 9200 Elasticsearch / 27017 MongoDB / 8088 XXL-JOB / 5173 Vite dev。

## 部署自检

1. `docker compose ps` — 6 个中间件容器状态 healthy
2. 打开 `http://localhost:8081/swagger-ui.html` 或 `/actuator/health` — 后端已起
3. 打开前端首页 — 能注册 / 登录
4. 首页输入主题 → 生成课件 → 进入课堂，逐页编辑 / 新增 / 删除 → 切到上课模式
5. 课堂里问一个课件内的问题 — 回答带页码引用且是流式输出，说明 RAG 与 SSE 链路通

## 常见问题

| 现象 | 原因 / 处理 |
|---|---|
| `Docker 引擎 150 秒内未就绪` | 手动打开 Docker Desktop 看状态；或确认 `docker ps` 能通（方式一支持任意 Docker 引擎） |
| 首次启动卡在拉镜像 | 配 `registry-mirrors`；ES 镜像来自 `docker.elastic.co`，必要时手动 `docker pull docker.elastic.co/elasticsearch/elasticsearch:8.15.3` |
| `sto-elasticsearch 未在限时内就绪` | `docker logs sto-elasticsearch` 看原因；内存不足调 `.env` 里的 `ES_JAVA_OPTS`（默认 `-Xms512m -Xmx1g`） |
| 找不到 `Nginx/nginx.exe` | 方式一需自行解压 nginx for Windows 到 `Nginx/`，见步骤 2 |
| 页面是 Nginx 欢迎页 / 接口 404 | 没把 `Code/Front/nginx/nginx.conf` 覆盖到 `Nginx/conf/nginx.conf` |
| 80 / 8081 端口被占用 | `scripts\stop.bat 80` 或 `stop.bat 8081`；8081 也可能是上次遗留的 backend 容器（脚本会自动 stop） |
| 3306 被本机 MySQL 占用 | 容器固定映射 3307，后端需 `MYSQL_PORT=3307`；改 `.env` 的 `MYSQL_PORT_HOST` 后同步改后端 |
| AI 生成 / 问答报鉴权错误 | 没配 DashScope Key，见步骤 3 |
| SSE 回答一次性吐出 | 自建反代缺少 `proxy_buffering off`；入库的 nginx.conf 已配置 |
| 改了源码页面没变化 | 无热更新，重跑启动器或手动 build + Ctrl+F5 |
| 数据丢失 | `docker compose stop` 保留数据卷，只有 `down -v` 会清空 |

若仍失败，先看 `logs/backend.err.log`、`Nginx/logs/error.log` 与 `docker compose logs <服务名>`。

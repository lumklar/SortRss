# 安装与部署

SortRss 提供四类形态。下面命令中的 `gradlew` 在 Windows 上换成 `gradlew.bat`。

## 服务端（jar）

需要 JDK 21+。

```bash
./gradlew :server:bootstrap:bootJar
java -jar server/bootstrap/build/libs/bootstrap-<版本>.jar
```

默认监听 `80` 端口，SQLite 数据库在 `./data/rss.db`。可通过命令行参数或环境变量覆盖：

| 配置项 | 默认值 | 说明 |
| --- | --- | --- |
| `--server.port` | `80` | HTTP 端口 |
| `SQLITE_DB_PATH` | `./data/rss.db` | SQLite 数据库路径 |
| `--sortrss.sync.enabled` | `true` | 是否开启后台同步 |
| `--sortrss.sync.tick-ms` | `60000` | 同步扫描间隔（毫秒） |
| `--sortrss.digest.enabled` | `true` | 是否开启自动聚合 |
| `--sortrss.digest.tick-ms` | `60000` | 聚合扫描间隔（毫秒） |

首次启动会自动建表并补齐业务唯一索引（SQLite 兼容层）。启动后可用 `GET /feed/fever` 接入数据源。

## 服务端（Docker）

```bash
# 构建镜像（详见仓库 scripts/docker/）
docker build -f scripts/docker/jvm-with-frontend/Dockerfile -t sortrss .
docker run -p 80:80 -v sortrss-data:/data sortrss
```

容器内数据库路径为 `/data/rss.db`；镜像入口固定使用 `--server.port=80`。

## Web

```bash
# js
./gradlew :app:webApp:jsBrowserDistribution
# wasmJs
./gradlew :app:webApp:wasmJsBrowserDistribution
```

产物在 `app/webApp/build/dist/` 下，作为静态站点部署即可。客户端默认 `mock` 数据风味，接入真实后端需使用 `network` 风味（`FLAVOR_DATA=network`）。

## Windows 桌面端

```bash
./gradlew :app:desktopApp:run
```

打包分发产物见仓库开发文档 `docs/dev/build-and-release.md`（不在本站发布）。

## Android

```bash
# debug APK
./gradlew :app:androidApp:assembleDebug
# network 风味 release APK
./gradlew release-apk-network
```

APK 产物在 `app/androidApp/build/outputs/apk/debug/` 或 `build/release/`。签名配置方法见仓库开发文档。

## 验证安装

服务端起来后：

```bash
curl -i "http://localhost/feed/fever?endpoint=<Fever API 地址>&username=<用户名>&password=<API Key>"
```

响应头应包含 `X-Access-Key` 和 `X-Data-Source-Id`。后续用 `X-Access-Key` 请求头调用 `GET /feed/current` 即可拿到聚合结果。详见[功能说明](features.md)。

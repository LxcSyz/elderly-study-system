# 老年数字素养学习系统（Elderly Study System）

面向中老年用户的全栈数字技能学习与智慧助老平台，融合**适老化交互、语音朗读与语音输入、AI 智能问答与陪伴、本地政务便民、积分激励体系、Spark 离线学情分析与混合课程推荐**，同时提供 Web 移动端、Android 客户端与后台管理系统。

---

## 核心特色

- **全链路适老化体验**：支持标准 / 大号 / 特大号三档字号缩放、字体加粗、行距调节与高对比度模式；大按钮、清晰反馈、极简层级。
- **自然语音交互**：内置分段流式文本转语音（TTS，基于 ChatTTS，支持多音色与语速切换、自动回退浏览器朗读）与语音识别输入（ASR，支持原生识别、Web Speech API 与本地 FunASR 兜底）。
- **AI 智能问答与情感陪伴**：接入 DeepSeek 大模型并用大白话回答手机操作、政务办事与反诈问题，无密钥或离线时自动降级到内置 FAQ 知识库；提供温柔陪伴对话与每日学习简报。
- **Spark 8 大离线分析与混合推荐**：支持本地内嵌与 Hadoop YARN 集群双模式运行，产出人群聚类、课程热度、学习趋势、关联规则、热点词频、ItemCF、ALS 协同过滤与问答业务分类，并与内容相似、热门补位融合为线上混合推荐。
- **生产级安全与工程规范**：Spring Security + 无状态 JWT 实时状态核验、操作日志敏感字段脱敏、文件上传魔数校验、Flyway 增量迁移与 Git 凭据安全审计。

---

## 功能模块

### 老人端（移动端 H5 / Android）
| 模块 | 说明 |
|---|---|
| 首页与课程发现 | 轮播引导、公告栏、常用功能快捷入口、分类导航、个性化推荐课程 |
| 课程学习 | 支持视频播放、图文教程、分步放大示意图、阅读字号调节与全篇分段语音朗读 |
| AI 智能问答 | 打字或语音提问、高频快捷问题、回答一键朗读、官方核实 FAQ 标注 |
| AI 陪伴与天气 | 天气实况与灾害预警播报、温柔陪伴对话、每日贴心学习建议 |
| 定时语音提醒 | 支持每日 / 每周 / 每月 / 单次提醒，到点弹窗并自动语音播报（吃药、缴费等） |
| 政务便民与激励 | 按省市区展示本地政务政策与办事入口、每日打卡、积分明细、福利奖品兑换、收藏与消息中心 |
| 适老化显示设置 | 字号缩放、字体加粗、行距调节、高对比度开关、常住地区与密码修改 |

### 管理后台（管理员 / 课程管理员）
| 模块 | 说明 |
|---|---|
| 数据看板与 Spark 任务 | 可视化展示聚类人群、课程热度、30 天学习趋势、关联规则、词频与分类置信度；支持单任务与一键全跑 |
| 分类人工复核 | 对 AI 问答文本分类结果人工标注与复核，沉淀独立评估集 |
| 内容与运营管理 | 课程图文/视频编辑（富文本编辑器）、分类管理、公告发布、FAQ 维护、政务指南、陪伴话术与奖品兑换核销 |
| 语音与系统管理 | TTS 音频预热与缓存管理、用户与角色权限（RBAC）、数据字典、系统参数配置、管理员操作审计日志 |

---

## 技术栈

| 层级 | 技术选型 |
|---|---|
| 前端 | Vue 3、TypeScript、Vite 5、Vant 4、Pinia、Vue Router、ECharts 5、wangEditor 5 |
| 移动端 | Capacitor 7（`frontend/android/`）及轻量 WebView 套壳（`android-app/`） |
| 后端 | Java 17、Spring Boot 3.2、Spring Security、JWT（jjwt 0.12）、MyBatis-Plus 3.5、Flyway、MySQL 8 |
| 大数据分析 | Apache Spark 3.5 / 3.2（Spark SQL + MLlib）、Jieba 分词 |
| 语音与 AI | ChatTTS（HTTP / 直连 Python）、FunASR（Paraformer 中文识别）、DeepSeek Chat API、和风天气 API |
| 部署运维 | Nginx（HTTPS / HTTP2 / Gzip）、systemd 服务与定时备份脚本（`deploy/`） |

---

## 目录结构

```text
elderly-study-system/
├── backend/                # Spring Boot 后端服务与 Flyway 数据库迁移脚本（V1~V27）
├── frontend/               # Vue 3 + Vant 4 前端应用与 Capacitor Android 工程
├── spark-analysis/         # 独立 Spark 分析模块（8 个离线分析任务，可本地或提交 YARN）
├── android-app/            # 轻量原生 Android WebView 套壳工程
├── shared/                 # 前后端共享资源（分步课程教程定义 course-tutorials.json）
├── assets/seed/uploads/    # 预置课程封面与种子媒体资源
├── deploy/                 # 生产部署模板（Nginx、systemd、JVM 参数、自动备份与巡检脚本）
├── tools/                  # 语音服务（tts_server.py / asr_server.py）、打包、独立校验与 Git 审计脚本
└── docs/                   # 部署指南、推荐策略与模拟数据验证文档
```

---

## Spark 8 大分析任务

| 任务标识 | 算法 / 方法 | 核心产出与评估口径 |
|---|---|---|
| `kmeans` | 标准化 + K-Means 聚类 | 按活跃天数、日均学习时长、完成率划分相对活跃度分组，输出轮廓系数 |
| `course_hot` | 独立用户去重聚合 | 课程独立学习用户排行与分类参与占比 |
| `study_trend` | 按日增量聚合 | 每日独立活跃用户数与上报新增学习分钟数 |
| `fp_growth` | FP-Growth 频繁项集 | 单前件课程共学关联规则（要求 `lift > 1.05` 且共学人数 ≥ 5） |
| `word_freq` | Jieba 分词 + 去重计数 | AI 问答热点词 Top 20（单条提问重复词仅计一次，频次 ≥ 3） |
| `item_cf` | 物品协同过滤 | 基于有效学习行为计算课程相似度与 Top 5 推荐，对比热门基线 Recall@5 |
| `als_recommend` | 隐式反馈 ALS 矩阵分解 | 综合进度、完成度与时长构建偏好分，输出组内归一化 Top 5 推荐 |
| `text_classify` | TF-IDF + 多项式朴素贝叶斯 | 按省统计提问业务分布与置信度，支持低置信度拒识与人工标签独立评估 |

---

## 本地快速启动

### 1. 环境准备
- **JDK 17**、**Maven 3.8+**
- **Node.js 18+**（含 npm）
- **MySQL 8.0+**
- （可选）Python 3.10+：仅在使用本地 ChatTTS 或 FunASR 语音服务时需要

### 2. 初始化数据库与私有配置
1. 参考 [deploy/mysql-users.sql.example](deploy/mysql-users.sql.example) 创建数据库 `elderly_study` 与应用账号。
2. 复制 [deploy/application-local.yml.example](deploy/application-local.yml.example) 为 `backend/config/application-local.yml`，填写本机数据库密码、随机 JWT 密钥（至少 32 位）以及可选的 DeepSeek / 天气 API Key。私有配置文件已被 `.gitignore` 忽略，不会提交到仓库。
3. （可选）将 `assets/seed/uploads/` 复制到项目根目录 `uploads/`，以便本地预览预置课程封面。

### 3. 启动后端与 Spark 模块
在项目根目录依次执行：

```powershell
# 安装本地 Spark 分析模块
mvn -f spark-analysis/pom.xml install

# 启动 Spring Boot 后端（默认监听 8081，空库自动执行 Flyway 迁移）
mvn -f backend/pom.xml spring-boot:run
```

> 首次启动空库时，可通过 `BOOTSTRAP_ADMIN_ENABLED=true` 配合 `BOOTSTRAP_ADMIN_USERNAME` / `BOOTSTRAP_ADMIN_PASSWORD` 显式初始化管理员账号，仓库不预置默认管理员密码。

### 4. 启动前端
另开终端执行：

```powershell
npm --prefix frontend ci
npm --prefix frontend run dev
```

访问 `http://localhost:5173/`（前端开发服务器已自动将 `/api` 和 `/uploads` 代理至 `http://localhost:8081`）。

### 5. （可选）启动本地语音服务
- **ChatTTS 朗读服务**：`python tools/tts_server.py --port 5050`（详见 [docs/tts-deployment.md](docs/tts-deployment.md)）
- **FunASR 语音识别服务**：`python tools/asr_server.py --port 10096`

未部署语音服务时，前端朗读会自动降级为浏览器语音合成，不影响核心业务体验。

---

## 测试与安全审计

```powershell
# 前端单元测试与生产构建
npm --prefix frontend test
npm --prefix frontend run build

# 后端单元测试
mvn -f backend/pom.xml test

# Spark 分析回归测试
mvn -f spark-analysis/pom.xml test

# 仓库与工作区凭据安全审计（仅报告路径与问题类别，不打印密钥）
python tools/audit_git.py --worktree
python tools/audit_git.py
```

---

## 延伸文档

- [首次部署步骤](docs/first-deployment.md)
- [生产环境配置指南](docs/server-deployment.md)
- [语音服务（ChatTTS）部署说明](docs/tts-deployment.md)
- [混合课程推荐策略](docs/hybrid-course-recommendation.md)
- [模拟数据验证范围与限制](docs/current-mock-spark-validation.md)

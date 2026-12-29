# 在线考试系统（Java 实训项目）

基于 **RuoYi-Cloud-Plus 2.6.2 + plus-ui v5.6.2-v2.6.2** 裁剪搭建的微服务项目，供 Java 实训使用。

> **分支说明**
> - `main`：学员实训基座，仅保留系统管理、认证网关与中间件接入示例，考试业务由学员自行开发；
> - `prd`（当前分支）：完整参考实现，包含题库、组卷、在线考试、补考、成绩查询的前后端代码、建表/菜单/演示数据 SQL，以及 Redis、RabbitMQ、xxl-job 落地代码，供学员演示与对照学习。

## 技术栈

| 分类 | 技术 |
| --- | --- |
| 后端 | JDK 17、Spring Boot 3.5.15、Spring Cloud 2025.0.3、Spring Cloud Alibaba 2025.0.0.0、MyBatis-Plus、Dubbo、Sa-Token |
| 中间件 | MySQL 8、Redis、Nacos、RabbitMQ、xxl-job |
| 前端 | Vue 3、TypeScript、Element Plus、Vite、Pinia |

## 当前已完成范围（prd 完整参考实现）

- **系统管理可用**：用户、角色、菜单、部门、岗位、字典、参数、通知公告、操作日志、登录日志等（若依自带）。
- **认证与网关可用**：登录、权限校验、网关路由（`/auth/**`、`/system/**`、`/monitor/**`、`/exam/**`）。
- **题库管理（出题人）**：题目列表、筛选、分页、新增/编辑/删除；支持单选、多选、判断三种题型及选项与答案校验；被试卷引用的题目禁止删除。
- **考试与组卷管理（老师）**：试卷列表、手动组卷、随机组卷、草稿/发布/结束状态流转、发布校验、删除草稿、按自己试卷查询学生成绩。
- **学生在线考试**：我的考试列表与倒计时、开始考试/补考、作答保存与刷新恢复、交卷判分、成绩详情（首考与补考双轮明细、答案与解析）。
- **补考与缺考规则**：首考不及格进入待补考（3 小时窗口、仅 1 次补考、同卷）；补考及格/不及格/缺考、首次未考缺考判定。
- **Redis / RabbitMQ / xxl-job**：
  - Redis 5 号库：开始/交卷分布式锁、作答进度 Hash 缓存（交卷后清理）、MQ 消费幂等标记；
  - RabbitMQ：交卷事务提交后发送结果消息，消费幂等写入 `exam_result_log` 流水；
  - xxl-job：`examTimeoutAutoSubmitHandler`（超时自动交卷）、`examRetakeTimeoutHandler`（结束到期试卷、补考超时缺考、首次未考缺考）。
- **统一库 `ry-cloud`**：若依系统表与 `exam_question`、`exam_paper`、`exam_paper_question`、`exam_record`、`exam_answer`、`exam_result_log` 6 张考试业务表同库；`prd` 分支同时提供建表、菜单权限与演示数据 SQL。

业务功能需求见 [docs/需求文档.md](docs/需求文档.md)，技术实现与业务逻辑设计见 [docs/设计文档.md](docs/设计文档.md)。

## 目录结构

```
spring-exam-test/
├── ruoyi-auth/            # 认证服务(9210)
├── ruoyi-gateway/         # 网关服务(8080)
├── ruoyi-api/             # 服务间接口定义
├── ruoyi-common/          # 公共模块
├── ruoyi-modules/
│   ├── ruoyi-system/      # 系统管理服务(9201)
│   └── ruoyi-exam/        # 考试业务模块(9206，prd 分支含完整参考实现)
├── ui/                    # 前端 plus-ui (Vue3 + ElementPlus)
├── script/
│   ├── config/nacos/      # Nacos 配置文件(dev 命名空间)
│   ├── nacos/publish-config.sh  # 发布配置到本机 Nacos
│   └── sql/               # 初始化 SQL
└── docs/
    ├── 需求文档.md         # 功能需求与业务规则
    └── 设计文档.md         # 架构、库表、接口、页面与中间件设计
```

## 本机环境约定

项目当前配置默认连接**本机已安装的中间件**，如与本机不一致请修改 `script/config/nacos/*.yml` 后重新发布：

| 服务 | 地址 | 账号 / 密码 | 说明 |
| --- | --- | --- | --- |
| MySQL | 127.0.0.1:3306 | root / etoak | 统一数据库 `ry-cloud`（若依系统表 + 考试业务表共用） |
| Redis | 127.0.0.1:6379 | 无密码 | 使用 5 号库，避免与其他项目冲突 |
| Nacos | 127.0.0.1:8848 | 未开启鉴权 | 服务端 8848，控制台 18080，命名空间 `dev` |
| RabbitMQ | 127.0.0.1:5672 | admin / admin123 | 管理端 http://127.0.0.1:15672 |
| xxl-job-admin | http://127.0.0.1:9080 | 按本机已有调度中心 | accessToken 为空 |

服务端口：网关 `8080`、系统 `9201`、认证 `9210`、考试 `9206`、xxl-job 执行器 `19999`。

## 本地启动步骤

### 1. 启动中间件

确保本机 MySQL、Redis、Nacos、RabbitMQ、xxl-job-admin 已启动。

### 2. 初始化数据库与 Nacos 配置

**方式一：一键初始化（推荐）**

```bash
bash script/init-local.sh
```

脚本会依次完成：检查 MySQL 连接 → 首次导入 `ry-cloud.sql`（已存在则跳过）→ 执行 `exam-init.sql` → 在 `prd` 分支自动创建考试业务表、初始化考试菜单权限并导入演示数据 → 创建 Nacos `dev` 命名空间 → 发布 `script/config/nacos/*.yml` 到 Nacos。

> `prd` 分支比 `main` 多出 `script/sql/exam-schema.sql`、`exam-menu.sql`、`exam-demo.sql` 三个 SQL；`init-local.sh` 会检测到这些文件并执行。若已存在考试业务数据则跳过演示数据导入，使用 `bash script/init-local.sh --reset --skip-nacos` 可重新初始化全套演示数据。

可选参数：

```bash
bash script/init-local.sh --reset        # 删除并重建 ry-cloud 后重新初始化（同时清理旧的 ry-exam 库）
bash script/init-local.sh --skip-nacos   # 只初始化数据库，不发布 Nacos 配置
```

连接信息可用环境变量覆盖：`MYSQL_HOST`、`MYSQL_PORT`、`MYSQL_USER`、`MYSQL_PASSWORD`（默认 `root/etoak`）、`NACOS_ADDR`（默认 `http://127.0.0.1:8848`）。

**方式二：手动分步执行**

```bash
# 1) 初始化基础数据（也可在项目根目录执行 mysql ... < script/sql/init-all.sql）
mysql -h127.0.0.1 -uroot -petoak --default-character-set=utf8mb4 < script/sql/ry-cloud.sql
mysql -h127.0.0.1 -uroot -petoak --default-character-set=utf8mb4 < script/sql/exam-init.sql
# prd 分支：考试业务表、菜单权限、演示数据
mysql -h127.0.0.1 -uroot -petoak --default-character-set=utf8mb4 < script/sql/exam-schema.sql
mysql -h127.0.0.1 -uroot -petoak --default-character-set=utf8mb4 < script/sql/exam-menu.sql
mysql -h127.0.0.1 -uroot -petoak --default-character-set=utf8mb4 < script/sql/exam-demo.sql
mysql -h127.0.0.1 -uroot -petoak --default-character-set=utf8mb4 < script/sql/nacos-namespace.sql

# 2) 发布 Nacos 配置到 dev 命名空间
bash script/nacos/publish-config.sh
```

- `ry-cloud.sql`：若依系统表与基础数据（首次初始化用）
- `exam-init.sql`：在 `ry-cloud` 库中初始化 **出题人/老师/学生** 角色与演示账号，清理已裁剪模块的菜单（可重复执行）
- `exam-schema.sql`（prd 新增）：在 `ry-cloud` 库创建 6 张 `exam_*` 业务表（可重复执行）
- `exam-menu.sql`（prd 新增）：初始化「在线考试」目录及题库、考试列表、成绩查询、我的考试、答题页、成绩详情菜单与角色授权（可重复执行）
- `exam-demo.sql`（prd 新增）：预置 14 道题目、3 份不同状态试卷、3 条演示考试记录及作答/结果流水，便于直接演示
- `nacos-namespace.sql`：在本机 Nacos 中创建 `dev` 命名空间（可重复执行）
- `init-all.sql`：上述 SQL 的 MySQL 客户端入口（`SOURCE` 方式，必须在项目根目录执行，仅首次初始化使用）

### 3. 编译后端

```bash
mvn -DskipTests package
```

### 4. 启动后端服务（4 个终端）

> Windows 下必须加 `-Dfile.encoding=UTF-8`，否则 Nacos 中的中文配置会解析失败。
> 建议按 **系统 → 认证 → 考试 → 网关（最后启动）** 的顺序启动：认证服务依赖系统服务的 Dubbo 接口，网关放在其他服务注册完成后再启动，避免网关暂时发现不到实例。

```bash
java -Dfile.encoding=UTF-8 -jar ruoyi-modules/ruoyi-system/target/ruoyi-system.jar
java -Dfile.encoding=UTF-8 -jar ruoyi-auth/target/ruoyi-auth.jar
java -Dfile.encoding=UTF-8 -jar ruoyi-gateway/target/ruoyi-gateway.jar
java -Dfile.encoding=UTF-8 -jar ruoyi-modules/ruoyi-exam/target/ruoyi-exam.jar
```

### 5. 启动前端

```bash
cd ui
npm install
npm run dev
```

访问 http://localhost:80 。

### 6. 演示账号

| 账号 | 密码 | 角色 |
| --- | --- | --- |
| admin | admin123 | 超级管理员 |
| setter01 | admin123 | 出题人 |
| teacher01 | admin123 | 老师 |
| student01 / student02 | admin123 | 学生 |

> `prd` 分支已为出题人/老师/学生配置对应菜单与按钮权限（`exam-menu.sql`）；`main` 分支基座不含考试菜单，需学员自行配置。
> 本地开发环境已在 `ruoyi-auth.yml` 中关闭验证码（`captcha.enabled: false`）。

**演示数据说明（`exam-demo.sql`）**：

- 题库 14 道：单选 6 道、多选 4 道、判断 4 道；
- 试卷 3 份：`Java 基础阶段测试`（已发布，进行中可考）、`Java 面向对象与集合专项练习（草稿）`（草稿）、`Java 基础阶段测验（已结束）`（已结束）；
- 考试记录 3 条：`student02` 在已发布试卷首考 50 分待补考（补考截止时间为导库时刻 +160 分钟，便于直接演示补考流程）；`student01` 在已结束试卷 80 分通过；`student02` 在已结束试卷首考 50 分后补考超时缺考（最终 0 分）。

### 7. xxl-job 任务配置

执行器 `ruoyi-exam-executor` 启动 `ruoyi-exam` 后会自动注册到本机调度中心（`http://127.0.0.1:9080`，执行器地址 `http://<本机IP>:19999/`）。

在调度中心「任务管理」中，选择执行器 `ruoyi-exam-executor` 创建两条 BEAN 类型任务，调度类型 Cron、表达式 `0 * * * * ?`（每分钟执行），运行模式 BEAN，路由策略「第一个」，阻塞策略「单机串行」：

| 任务说明 | JobHandler | 参数 | 作用 |
| --- | --- | --- | --- |
| 考试超时自动交卷 | `examTimeoutAutoSubmitHandler` | 空 | 扫描作答截止时间已过的 `IN_PROGRESS` / `RETAKE_IN_PROGRESS` 记录，自动判分交卷 |
| 补考超时与缺考判定 | `examRetakeTimeoutHandler` | 空 | 结束到期试卷、补考超时未参加判缺考、已结束试卷首次未考判缺考 |

> 两条任务均支持重复执行（幂等）。本机已配置并验证通过；换到其他机器时按上表在调度中心手动创建即可，无需重启后端。

## 技术接入已验证项

| 技术 | 验证方式 | 结果 |
| --- | --- | --- |
| MySQL | 系统管理登录、用户信息查询 | 正常 |
| Redis | 登录 Token、Dubbo 元数据写入 5 号库 | 正常 |
| Nacos | `dev` 命名空间配置加载、服务注册发现 | 正常 |
| RabbitMQ | 启动时自动声明 `exam.exchange` / `exam.result.queue`；向交换机发送测试消息 | 监听器日志收到消息 |
| xxl-job | 执行器 `ruoyi-exam-executor` 注册到本机调度中心，处理器 `examRetakeTimeoutHandler` 注册成功 | 正常 |
| 网关路由 | 登录后带 Token 访问 `GET /exam/health` | 返回 `ruoyi-exam service is running` |

## 常见问题

1. **登录报 `RPC异常` / `No provider available`**：认证服务先于系统服务启动，Dubbo 未发现提供者。请先启动 `ruoyi-system`，再启动或重启 `ruoyi-auth`。
2. **网关报 `No servers available for service` / `服务未找到`**：网关启动早于业务服务注册完成，请等待实例注册后重试或重启 `ruoyi-gateway`。
3. **中文配置解析异常 `MalformedInputException`**：启动参数缺少 `-Dfile.encoding=UTF-8`。
4. **Redis 报 `AUTH` 相关错误**：本机 Redis 无密码时，`application-common.yml` 中不要配置 `password` 项。
5. **头像上传**：文件服务模块已裁剪，头像上传功能已停用。
6. **修改 Nacos 配置**：修改 `script/config/nacos/*.yml` 后执行 `bash script/nacos/publish-config.sh`，或直接在 Nacos 控制台修改；部分配置需重启对应服务生效。

#!/usr/bin/env bash
# ============================================================
# 本机开发环境一键初始化脚本
# 作用：
#   1. 初始化 MySQL 统一库 ry-cloud(若依系统表 + 角色与演示账号，考试业务表也建在该库)、Nacos dev 命名空间
#   2. 发布 Nacos 配置：script/config/nacos/*.yml -> dev 命名空间
#
# 用法（在项目根目录或任意目录执行均可）：
#   bash script/init-local.sh
#   bash script/init-local.sh --reset          # 删除并重建 ry-cloud 后重新初始化(同时清理旧的 ry-exam 库)
#   bash script/init-local.sh --skip-nacos     # 只初始化数据库，不发布 Nacos 配置
#
# 可通过环境变量覆盖默认连接信息：
#   MYSQL_HOST=127.0.0.1 MYSQL_PORT=3306 MYSQL_USER=root MYSQL_PASSWORD=etoak \
#   NACOS_ADDR=http://127.0.0.1:8848 bash script/init-local.sh
# ============================================================

set -e

cd "$(dirname "$0")/.."

MYSQL_HOST="${MYSQL_HOST:-127.0.0.1}"
MYSQL_PORT="${MYSQL_PORT:-3306}"
MYSQL_USER="${MYSQL_USER:-root}"
MYSQL_PASSWORD="${MYSQL_PASSWORD:-etoak}"
NACOS_ADDR="${NACOS_ADDR:-http://127.0.0.1:8848}"

RESET=0
SKIP_NACOS=0

for arg in "$@"; do
  case "$arg" in
    --reset) RESET=1 ;;
    --skip-nacos) SKIP_NACOS=1 ;;
    -h|--help)
      sed -n '2,18p' "$0"
      exit 0
      ;;
    *)
      echo "未知参数: $arg（可用: --reset --skip-nacos --help）"
      exit 1
      ;;
  esac
done

run_mysql() {
  MYSQL_PWD="$MYSQL_PASSWORD" mysql -h"$MYSQL_HOST" -P"$MYSQL_PORT" -u"$MYSQL_USER" --default-character-set=utf8mb4 "$@"
}

echo "==> [1/4] 检查 MySQL 连接 $MYSQL_USER@$MYSQL_HOST:$MYSQL_PORT"
if ! run_mysql -N -e "SELECT 1" >/dev/null 2>&1; then
  echo "MySQL 连接失败，请确认 MySQL 已启动，且账号密码/地址端口正确"
  exit 1
fi

if [ "$RESET" = "1" ]; then
  echo "==> [--reset] 删除旧的 ry-cloud 数据库(并清理已废弃的 ry-exam)"
  run_mysql -e "DROP DATABASE IF EXISTS \`ry-cloud\`; DROP DATABASE IF EXISTS \`ry-exam\`;"
fi

echo "==> [2/4] 初始化统一库 ry-cloud"
RY_CLOUD_EXISTS=$(run_mysql -N -e "SELECT COUNT(*) FROM information_schema.schemata WHERE schema_name = 'ry-cloud'")
if [ "$RY_CLOUD_EXISTS" = "0" ]; then
  echo "    导入 script/sql/ry-cloud.sql ..."
  run_mysql < script/sql/ry-cloud.sql
else
  echo "    ry-cloud 已存在，跳过导入（如需重装请加 --reset）"
fi

echo "==> [3/4] 初始化业务角色/演示账号/Nacos 命名空间"
run_mysql < script/sql/exam-init.sql
# prd 参考实现：存在考试业务 SQL 时一并初始化业务表、菜单权限与演示数据（main 基座分支无这些文件会自动跳过）
if [ -f script/sql/exam-schema.sql ]; then
  echo "    创建考试业务表 script/sql/exam-schema.sql ..."
  run_mysql < script/sql/exam-schema.sql
  echo "    初始化考试菜单与权限 script/sql/exam-menu.sql ..."
  run_mysql < script/sql/exam-menu.sql
  if [ "$(run_mysql -N -e "SELECT COUNT(*) FROM \`ry-cloud\`.exam_paper")" = "0" ]; then
    echo "    导入考试演示数据 script/sql/exam-demo.sql ..."
    run_mysql < script/sql/exam-demo.sql
  else
    echo "    已存在考试业务数据，跳过演示数据导入（如需重装演示数据请使用 --reset）"
  fi
fi
if [ "$(run_mysql -N -e "SELECT COUNT(*) FROM information_schema.schemata WHERE schema_name = 'nacos'")" = "1" ]; then
  run_mysql < script/sql/nacos-namespace.sql
else
  echo "    未找到本机 Nacos 配置库 nacos，跳过 dev 命名空间初始化（使用外置 Nacos 时请在控制台手动创建 dev 命名空间）"
fi

if [ "$SKIP_NACOS" = "0" ]; then
  echo "==> [4/4] 发布 Nacos 配置到 $NACOS_ADDR"
  bash script/nacos/publish-config.sh "$NACOS_ADDR"
else
  echo "==> [4/4] 已指定 --skip-nacos，跳过 Nacos 配置发布"
fi

echo ""
echo "初始化完成。后续步骤："
echo "  mvn -DskipTests package"
echo "  按 README 启动 ruoyi-system、ruoyi-auth、ruoyi-gateway、ruoyi-exam 与前端"

#!/usr/bin/env bash
# 将 script/config/nacos 下的配置文件发布到本机 Nacos 的 dev 命名空间
# 前提：本机 Nacos 已启动，且 dev 命名空间已存在(执行过 script/sql/nacos-namespace.sql)
# 用法：bash script/nacos/publish-config.sh [Nacos地址，默认 http://127.0.0.1:8848]

set -e

NACOS_ADDR="${1:-http://127.0.0.1:8848}"
CONFIG_DIR="$(cd "$(dirname "$0")/../config/nacos" && pwd)"

FILES=(
  "application-common.yml"
  "datasource.yml"
  "ruoyi-gateway.yml"
  "ruoyi-auth.yml"
  "ruoyi-system.yml"
  "ruoyi-exam.yml"
)

# 进入配置目录，使用相对文件名传给 curl（兼容 Windows git-bash 下的 curl）
cd "$CONFIG_DIR"

for f in "${FILES[@]}"; do
  echo -n "publish $f -> "
  curl -s -m 10 -X POST "$NACOS_ADDR/nacos/v3/admin/cs/config" \
    -H "Content-Type: application/x-www-form-urlencoded" \
    --data-urlencode "dataId=$f" \
    --data-urlencode "groupName=DEFAULT_GROUP" \
    --data-urlencode "namespaceId=dev" \
    --data-urlencode "type=yaml" \
    --data-urlencode "content@$f"
  echo
done

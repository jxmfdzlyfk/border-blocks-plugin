#!/usr/bin/env bash
# 构建 BorderBlocks 插件 jar（无需 Maven）。
# 依赖已下载到 .lib/，编译并打包为 dist/BorderBlocks-1.0.0.jar。
# 注意：Paper 服务器自带 Gson，因此最终 jar 不打包 Gson。
set -euo pipefail
cd "$(dirname "$0")"

rm -rf out dist .tmpjar
mkdir -p out dist .tmpjar

CP=$(ls .lib/*.jar | tr '\n' ':')

# 1. 编译（一次性 javac；排除 .lib/out/dist/.tmpjar/vanilla-assets/.git）
SRCS=$(find . \( -path ./.lib -o -path ./out -o -path ./dist -o -path ./.tmpjar -o -path ./vanilla-assets -o -path ./.git \) -prune \
   -o -name "*.java" -print)
if [ -z "$SRCS" ]; then echo "no sources"; exit 1; fi
# 用 @argfile 一次性编译；失败时把 stderr 原样打印
printf '%s\n' "$SRCS" > .tmpjar/srcs.txt
if ! javac -d out -cp "$CP" -nowarn "@.tmpjar/srcs.txt" 2> .tmpjar/javac.err; then
  echo "===== javac FAILED, errors: ====="
  cat .tmpjar/javac.err
  exit 1
fi

# 2. 复制资源
cp border-blocks/src/main/resources/plugin.yml out/
cp border-blocks/src/main/resources/config.yml out/
# 2.1 原版 1.21.11 贴图/模型/粒子（随 jar 附带，可供客户端资源包或 datapack 使用）
if [ -d vanilla-assets ]; then
  cp -r vanilla-assets out/
fi

# 3. 打包 jar
jar cfM dist/BorderBlocks-1.0.0.jar -C out .

echo "Built dist/BorderBlocks-1.0.0.jar"
ls -la dist/

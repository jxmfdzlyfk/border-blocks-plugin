#!/usr/bin/env bash
# 手动下载 Paper API 1.21.11 编译所需 jar（无需 Maven）。
# 单条失败不中断（CI 网络抖动容错）；build.sh 用实际存在的 .lib 编译。
set -uo pipefail

BASE=https://repo.maven.apache.org/maven2
PAPER=https://repo.papermc.io/repository/maven-public

LIB=".lib"
mkdir -p "$LIB"

fetch() {
    local url="$1" name="$2"
    if [[ -f "$LIB/$name" && -s "$LIB/$name" ]]; then
        echo "Using existing $name"
        return 0
    fi
    echo "Downloading $name ..."
    curl -L --retry 3 --retry-delay 2 -f -o "$LIB/$name" "$url"
}

# 核心：Paper API 快照
fetch "$PAPER/io/papermc/paper/paper-api/1.21.11-R0.1-SNAPSHOT/paper-api-1.21.11-R0.1-20251209.165129-1.jar" paper-api.jar

# 传递依赖
fetch "$BASE/net/kyori/adventure-api/4.25.0/adventure-api-4.25.0.jar" adventure-api.jar
fetch "$BASE/net/kyori/adventure-key/4.25.0/adventure-key-4.25.0.jar" adventure-key.jar
fetch "$BASE/net/kyori/option/1.0.0/option-1.0.0.jar" option.jar
fetch "$BASE/com/google/guava/guava/33.3.1-jre/guava-33.3.1-jre.jar" guava.jar
fetch "$BASE/com/google/code/gson/gson/2.11.0/gson-2.11.0.jar" gson.jar
fetch "$BASE/org/yaml/snakeyaml/2.2/snakeyaml-2.2.jar" snakeyaml.jar
fetch "$BASE/org/joml/joml/1.10.8/joml-1.10.8.jar" joml.jar
fetch "$BASE/it/unimi/dsi/fastutil/8.5.15/fastutil-8.5.15.jar" fastutil.jar
fetch "$BASE/org/apache/logging/log4j/log4j-api/2.24.1/log4j-api-2.24.1.jar" log4j-api.jar
fetch "$BASE/org/slf4j/slf4j-api/2.0.16/slf4j-api-2.0.16.jar" slf4j-api.jar
fetch "$BASE/com/mojang/brigadier/1.3.10/brigadier-1.3.10.jar" brigadier.jar
fetch "$BASE/net/md-5/bungeecord-chat/1.21-R0.2-deprecated%2Bbuild.21/bungeecord-chat-1.21-R0.2-deprecated%2Bbuild.21.jar" bungeecord-chat.jar
fetch "$BASE/com/google/errorprone/error_prone_annotations/2.36.0/error_prone_annotations-2.36.0.jar" error_prone_annotations.jar
fetch "$BASE/com/google/j2objc/j2objc-annotations/3.1/j2objc-annotations-3.1.jar" j2objc-annotations.jar
fetch "$BASE/org/checkerframework/checker-qual/3.49.2/checker-qual-3.49.2.jar" checker-qual.jar
fetch "$BASE/com/google/code/findbugs/jsr305/3.0.2/jsr305-3.0.2.jar" jsr305.jar
fetch "$BASE/com/google/guava/failureaccess/1.0.2/failureaccess-1.0.2.jar" failureaccess.jar

# adventure text 模块（编译可能需要）
fetch "$BASE/net/kyori/adventure-text-serializer-gson/4.25.0/adventure-text-serializer-gson-4.25.0.jar" adventure-text-serializer-gson.jar
fetch "$BASE/net/kyori/adventure-text-serializer-legacy/4.25.0/adventure-text-serializer-legacy-4.25.0.jar" adventure-text-serializer-legacy.jar
fetch "$BASE/net/kyori/adventure-text-serializer-plain/4.25.0/adventure-text-serializer-plain-4.25.0.jar" adventure-text-serializer-plain.jar
fetch "$BASE/net/kyori/adventure-text-serializer-json/4.25.0/adventure-text-serializer-json-4.25.0.jar" adventure-text-serializer-json.jar
fetch "$BASE/net/kyori/adventure-text-logger-slf4j/4.25.0/adventure-text-logger-slf4j-4.25.0.jar" adventure-text-logger-slf4j.jar
fetch "$BASE/net/kyori/examination-api/1.3.0/examination-api-1.3.0.jar" examination-api.jar
fetch "$BASE/net/kyori/examination-string/1.3.0/examination-string-1.3.0.jar" examination-string.jar

echo "All dependencies ready."
echo "--- .lib contents ---"
ls -la "$LIB"
echo "total jars: $(ls "$LIB"/*.jar 2>/dev/null | wc -l)"

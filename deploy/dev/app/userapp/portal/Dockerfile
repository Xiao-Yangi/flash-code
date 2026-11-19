## docker build -t flashcode/portal . 构建镜像
#FROM -jdk-slim
#
#MAINTAINER bitejiuyeke
#
#ENV TZ=Asia/Shanghai
#ENV MAVEN_VERSION=3.9.14
#ENV MAVEN_HOME=/opt/maven
#ENV PATH=$MAVEN_HOME/bin:$PATH
#
#RUN ln -snf /usr/share/zoneinfo/$TZ /etc/localtime && echo $TZ > /etc/timezone
#
## ---------- 1. 一次性安装所有系统依赖 ----------
#RUN apt-get update && \
#    apt-get install -y --no-install-recommends \
#        curl \
#        wget && \
#    rm -rf /var/lib/apt/lists/*
#
## ---------- 2. 安装 Maven（稳定缓存层） ----------
#RUN wget -q https://mirrors.tuna.tsinghua.edu.cn/apache/maven/maven-3/${MAVEN_VERSION}/binaries/apache-maven-${MAVEN_VERSION}-bin.tar.gz \
#    -O /tmp/maven.tar.gz && \
#    tar -xzf /tmp/maven.tar.gz -C /opt && \
#    ln -s /opt/apache-maven-${MAVEN_VERSION} /opt/maven && \
#    ln -s /opt/maven/bin/mvn /usr/local/bin/mvn && \
#    rm -f /tmp/maven.tar.gz
#
## ---------- 3. 安装 Node.js（稳定缓存层） ----------
#RUN curl -fsSL https://deb.nodesource.com/setup_20.x | bash - && \
#    apt-get update && \
#    apt-get install -y --no-install-recommends nodejs && \
#    rm -rf /var/lib/apt/lists/*
#
#CMD ["bash"]


# docker build -t flashcode/portal .
FROM openjdk:21-jdk-slim

LABEL maintainer="bitejiuyeke"

# ---------- 0. 替换 Debian 系统软件源为国内阿里云 (至关重要) ----------
# 这一步能确保后续所有 apt-get 命令极速响应
RUN sed -i 's/deb.debian.org/mirrors.aliyun.com/g' /etc/apt/sources.list.d/debian.sources 2>/dev/null || \
    sed -i 's/deb.debian.org/mirrors.aliyun.com/g' /etc/apt/sources.list

ENV TZ=Asia/Shanghai
ENV MAVEN_VERSION=3.9.6
ENV MAVEN_HOME=/opt/maven
ENV NODE_VERSION=20.11.0
ENV PATH=$MAVEN_HOME/bin:$PATH

RUN ln -snf /usr/share/zoneinfo/$TZ /etc/localtime && echo $TZ > /etc/timezone

# ---------- 1. 安装基础工具 ----------
RUN apt-get update && \
    apt-get install -y --no-install-recommends \
        curl \
        wget \
        xz-utils && \
    rm -rf /var/lib/apt/lists/*

# ---------- 2. 安装 Maven（华为云镜像） ----------
RUN wget -q --tries=3 --timeout=15 \
    https://repo.huaweicloud.com/apache/maven/maven-3/${MAVEN_VERSION}/binaries/apache-maven-${MAVEN_VERSION}-bin.tar.gz \
    -O /tmp/maven.tar.gz && \
    tar -xzf /tmp/maven.tar.gz -C /opt && \
    ln -s /opt/apache-maven-${MAVEN_VERSION} /opt/maven && \
    ln -s /opt/maven/bin/mvn /usr/local/bin/mvn && \
    rm -f /tmp/maven.tar.gz

# ---------- 3. 安装 Node.js（改用淘宝镜像直接下载解压，极速） ----------
RUN wget -q --tries=3 --timeout=15 \
    https://npmmirror.com/mirrors/node/v${NODE_VERSION}/node-v${NODE_VERSION}-linux-x64.tar.xz \
    -O /tmp/node.tar.xz && \
    tar -xf /tmp/node.tar.xz -C /usr/local --strip-components=1 && \
    rm -f /tmp/node.tar.xz

# ---------- 4. 安装 Chromium + ChromeDriver（Selenium 截图用） ----------
# 关键：必须装本地 driver，否则 Selenium Manager 会去 storage.googleapis.com 下载，国内必然超时
ENV CHROME_BIN=/usr/bin/chromium
ENV CHROMEDRIVER_BIN=/usr/bin/chromedriver
ENV SE_OFFLINE=true
ENV SE_AVOID_BROWSER_DOWNLOAD=true

RUN apt-get update && \
    apt-get install -y --no-install-recommends \
        chromium \
        chromium-driver \
        fonts-wqy-zenhei \
        fonts-liberation \
        fonts-dejavu-core \
        ca-certificates && \
    rm -rf /var/lib/apt/lists/* && \
    chromium --version && \
    chromedriver --version

CMD ["bash"]
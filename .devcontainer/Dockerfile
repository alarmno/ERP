FROM mcr.microsoft.com/devcontainers/java:1-17-bookworm

RUN apt-get update \
    && apt-get install -y --no-install-recommends curl unzip zip git ca-certificates \
    && rm -rf /var/lib/apt/lists/*

RUN mkdir -p /opt/android-sdk \
    && chown -R vscode:vscode /opt/android-sdk

ENV ANDROID_HOME=/opt/android-sdk
ENV ANDROID_SDK_ROOT=/opt/android-sdk
ENV PATH=${PATH}:/opt/android-sdk/cmdline-tools/latest/bin:/opt/android-sdk/platform-tools:/opt/android-sdk/emulator

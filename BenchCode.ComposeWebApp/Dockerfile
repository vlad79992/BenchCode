# syntax=docker/dockerfile:1.7

FROM mcr.microsoft.com/openjdk/jdk:25-ubuntu@sha256:36f2ed8d82d8a0b1741fe332a9de0ffa4ebf744292fd1a7b4d3c26cb25e64d56 AS jdk

FROM ubuntu:26.10@sha256:29ac5e68db830ab61b7d77c1ffdb78c73f0631de88a5d77bf4399868f64f38dd AS wasm-build
ARG TARGETARCH
ENV JAVA_HOME=/usr/lib/jvm/msopenjdk-25-${TARGETARCH}
ENV PATH=${JAVA_HOME}/bin:${PATH}
COPY --from=jdk /usr/lib/jvm/msopenjdk-25-${TARGETARCH} ${JAVA_HOME}
WORKDIR /app

RUN apt-get update && \
    apt-get install -y --no-install-recommends ca-certificates wget unzip brotli libstdc++6 libatomic1 && \
    rm -rf /var/lib/apt/lists/*

COPY kotlin* ./
RUN sed -i 's/\r$//' ./kotlin && chmod +x ./kotlin
COPY project.yaml libs.versions.toml ./
COPY shared/ ./shared/
COPY webApp/ ./webApp/

RUN sed -i '/^[[:space:]]*-[[:space:]]*androidApp[[:space:]]*$/d; /^[[:space:]]*-[[:space:]]*desktopApp[[:space:]]*$/d' project.yaml

ARG COMPOSE_WASM_VARIANT=release
RUN --mount=type=cache,target=/root/.cache \
    --mount=type=cache,target=/root/.kotlin \
    --mount=type=cache,target=/app/build \
    set -eu; \
    find /root/.cache /root/.kotlin /tmp -name "*.lock" -delete 2>/dev/null || true; \
    case "$COMPOSE_WASM_VARIANT" in \
      debug) task="_webApp_buildWasmJsAppWasmJsDebug" ;; \
      release) task="_webApp_buildWasmJsAppWasmJsRelease" ;; \
      *) echo "Unsupported COMPOSE_WASM_VARIANT: $COMPOSE_WASM_VARIANT" >&2; exit 1 ;; \
    esac; \
    ./kotlin build -m webApp -v "$COMPOSE_WASM_VARIANT"; \
    mkdir -p /app/export; \
    cp -a "build/tasks/$task/." /app/export/; \
    find /app/export -type f \( \
      -name '*.wasm' -o -name '*.js' -o -name '*.mjs' -o -name '*.css' -o \
      -name '*.html' -o -name '*.json' -o -name '*.svg' -o -name '*.txt' \
    \) -exec brotli --quality=11 --keep {} \;

FROM scratch AS frontend-export
COPY --from=wasm-build /app/export/ /

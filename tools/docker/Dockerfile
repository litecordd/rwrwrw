FROM eclipse-temurin:21-jre-jammy@sha256:8c2dddf1bb2a8455160f4e23080059de5003eddc5cb839130b177c6be0c2cfe0 AS java21
FROM python:3.12-slim-trixie@sha256:2b4f19dae3a777dfc3b76730bda1e82e1f66ab2a2686fa93ca78edbfb4f04ffe
RUN apt-get update \
 && apt-get install -y --no-install-recommends libaio1t64 libnuma1 libncurses6 libstdc++6 libfreetype6 libfontconfig1 ca-certificates tzdata \
 && rm -rf /var/lib/apt/lists/*
COPY --from=java21 /opt/java/openjdk /opt/java21
ENV JAVA21_HOME=/opt/java21
ENV PATH="/opt/java21/bin:${PATH}"
ENV PYTHONDONTWRITEBYTECODE=1
ENV PYTHONUNBUFFERED=1
WORKDIR /server

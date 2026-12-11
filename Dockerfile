# The game server with the browser client. It packages what Gradle has already built:
#   ./gradlew :apps:server:installDist :apps:web:wasmJsBrowserDistribution
#   docker build -t party-games-server .

FROM alpine:3.22 AS web
RUN apk add --no-cache brotli
COPY apps/web/build/dist/wasmJs/productionExecutable /web
# Compress once here, so the server does not have to on a small machine.
RUN rm -f /web/*.map \
    && find /web -type f ! -name '*.png' -exec sh -c 'for f; do brotli -f -q 11 "$f"; gzip -9 -k -f "$f"; done' sh {} +

FROM eclipse-temurin:21-jre-alpine
RUN adduser -D app
# The server runs as an ordinary user, so everything must be readable whatever the build machine set.
COPY --from=web --chmod=755 /web /srv/web
COPY --chmod=755 apps/server/build/install/server /srv/server
USER app
ENV WEB_DIR=/srv/web \
    JAVA_OPTS="-XX:MaxRAMPercentage=60 -XX:+UseSerialGC -Xss512k -XX:TieredStopAtLevel=1"
EXPOSE 8080
CMD ["/srv/server/bin/server"]

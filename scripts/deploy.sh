#!/bin/bash
set -e

APP_PORT=9090
DEPLOY_DIR="$HOME/rentix-deploy"
JAR_NAME="rentix.jar"

echo "Deploy klasörü: $DEPLOY_DIR"
mkdir -p "$DEPLOY_DIR"

if [ -f "$DEPLOY_DIR/app.pid" ]; then
    OLD_PID=$(cat "$DEPLOY_DIR/app.pid")
    if kill -0 "$OLD_PID" 2>/dev/null; then
        echo "Eski uygulama durduruluyor (PID: $OLD_PID)"
        kill "$OLD_PID" || true
        sleep 5
    fi
    rm -f "$DEPLOY_DIR/app.pid"
fi

PORT_PID=$(lsof -ti tcp:$APP_PORT || true)
if [ -n "$PORT_PID" ]; then
    echo "$APP_PORT portunu kullanan işlem durduruluyor (PID: $PORT_PID)"
    kill $PORT_PID || true
    sleep 5
fi

cp target/rentix-1.0-SNAPSHOT.jar "$DEPLOY_DIR/$JAR_NAME"

cd "$DEPLOY_DIR"
JENKINS_NODE_COOKIE=dontKillMe nohup java -jar "$JAR_NAME" --server.port=$APP_PORT > app.log 2>&1 &
echo $! > app.pid
echo "Uygulama başlatıldı (PID: $(cat app.pid))"

echo "Uygulamanın açılması bekleniyor..."
for i in $(seq 1 30); do
    if curl -s -o /dev/null -w "%{http_code}" "http://localhost:$APP_PORT/" | grep -q "200"; then
        echo "Deploy başarılı: http://localhost:$APP_PORT"
        exit 0
    fi
    sleep 2
done

echo "Uygulama 60 saniye içinde açılmadı. Son log satırları:"
tail -n 50 app.log
exit 1
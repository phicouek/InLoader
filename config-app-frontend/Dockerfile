# Stage 1: Build
FROM node:20-alpine AS build
WORKDIR /app
COPY config-app-frontend/package.json config-app-frontend/package-lock.json* ./
RUN npm ci
COPY config-app-frontend/ .
RUN npm run build

# Stage 2: Serve
FROM nginx:1.27-alpine
COPY --from=build /app/dist /usr/share/nginx/html
COPY config-app-frontend/nginx.conf /etc/nginx/conf.d/default.conf
RUN addgroup -S appgroup && adduser -S appuser -G appgroup && \
    chown -R appuser:appgroup /var/cache/nginx /var/log/nginx /var/run && \
    touch /run/nginx.pid && chown appuser:appgroup /run/nginx.pid
USER appuser
EXPOSE 80
HEALTHCHECK --interval=30s --timeout=3s --retries=3 \
  CMD wget -qO- http://localhost:80/ || exit 1

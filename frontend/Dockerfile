FROM node:20-alpine AS validate
WORKDIR /app
COPY package.json package-lock.json ./
RUN npm ci --no-audit --no-fund
COPY index.html 50x.html env-config.js ./
COPY assets ./assets
RUN npm run build

FROM nginx:1.27-alpine
ENV BACKEND_URL=http://backend:8080
ENV API_BASE_URL=/api

RUN rm -f /etc/nginx/conf.d/default.conf
COPY nginx.conf.template /etc/nginx/templates/default.conf.template
COPY 40-env-config.sh /docker-entrypoint.d/40-env-config.sh
RUN chmod +x /docker-entrypoint.d/40-env-config.sh

COPY --from=validate /app/index.html /usr/share/nginx/html/index.html
COPY --from=validate /app/50x.html /usr/share/nginx/html/50x.html
COPY --from=validate /app/env-config.js /usr/share/nginx/html/env-config.js
COPY --from=validate /app/assets /usr/share/nginx/html/assets

EXPOSE 80
HEALTHCHECK --interval=30s --timeout=5s --start-period=10s --retries=3 \
  CMD wget -qO- http://localhost:80/ >/dev/null || exit 1

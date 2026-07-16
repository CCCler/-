# syntax=docker/dockerfile:1

FROM node:22-alpine AS build
WORKDIR /workspace

COPY frontend/package.json frontend/package-lock.json ./
RUN npm install --no-audit --no-fund

COPY frontend/index.html frontend/tsconfig.json frontend/tsconfig.node.json frontend/vite.config.ts ./
COPY frontend/src ./src
# Only lightweight model metadata is built in. GLB binaries are mounted at runtime.
COPY frontend/public/models/*.json ./public/models/

RUN npm run build

FROM nginx:1.27-alpine AS runtime
RUN rm -rf /usr/share/nginx/html/* \
    && mkdir -p /opt/frontend
COPY --from=build /workspace/dist/ /opt/frontend/
COPY --from=build /workspace/dist/ /usr/share/nginx/html/

EXPOSE 80
CMD ["nginx", "-g", "daemon off;"]

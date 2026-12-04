# syntax=docker/dockerfile:1

# ---- Stage 1: build the React app (type check + Vite build) ----
FROM node:24-alpine AS build
WORKDIR /app

# Dependencies first: this layer is reused as long as package-lock.json does not change.
COPY package.json package-lock.json ./
RUN --mount=type=cache,target=/root/.npm npm ci

COPY . .
RUN npm run build

# ---- Stage 2: serve the built files with nginx, which also forwards /api to the backend ----
FROM nginx:1.29-alpine
COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /app/dist /usr/share/nginx/html
EXPOSE 80

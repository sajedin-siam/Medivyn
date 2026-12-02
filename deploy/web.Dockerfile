# The website: builds the React app, then serves it with Caddy, which also gets the HTTPS certificate
# and passes /api to the backend and /sso to Keycloak. Built from the repository root.
FROM node:26-alpine AS build
WORKDIR /app
COPY frontend/package.json frontend/package-lock.json ./
RUN npm ci
COPY frontend/ ./
ARG KEYCLOAK_URL
ENV VITE_API_MODE=live VITE_KEYCLOAK_URL=$KEYCLOAK_URL VITE_KEYCLOAK_CLIENT_ID=mediconnect-web
RUN npx vite build

FROM caddy:2-alpine
COPY deploy/Caddyfile /etc/caddy/Caddyfile
COPY --from=build /app/dist /srv

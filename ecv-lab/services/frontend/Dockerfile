# ---- build stage: compile the React app into static files ----
FROM node:22-alpine AS build
WORKDIR /app
COPY package.json *.crt ./
RUN if [ -f ci-ca.crt ]; then export NODE_EXTRA_CA_CERTS=/app/ci-ca.crt; fi && npm install --no-audit --no-fund
COPY . .
RUN npm run build

# ---- run stage: nginx serves the files and forwards /api to the gateway ----
FROM nginx:1.27-alpine
COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /app/dist /usr/share/nginx/html

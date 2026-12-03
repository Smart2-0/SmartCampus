# ============================================================
# Stage 1 : Build React.js (Node 20) — Compatible Vite & CRA
# ============================================================
FROM node:20-alpine AS build
WORKDIR /app

COPY package*.json ./
RUN npm ci

ARG VITE_API_URL=http://localhost:8080/api
ARG REACT_APP_API_URL=http://localhost:8080/api
ENV VITE_API_URL=$VITE_API_URL
ENV REACT_APP_API_URL=$REACT_APP_API_URL

COPY . .
RUN npm run build && \
    if [ -d "dist" ]; then mv dist output; \
    elif [ -d "build" ]; then mv build output; \
    else echo "Erreur : dossier dist/ ou build/ introuvable" && exit 1; fi

# ============================================================
# Stage 2 : Serveur Nginx (SPA Routing)
# ============================================================
FROM nginx:1.27-alpine

COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /app/output /usr/share/nginx/html

EXPOSE 80
CMD ["nginx", "-g", "daemon off;"]

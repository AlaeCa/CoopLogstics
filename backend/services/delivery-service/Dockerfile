# syntax=docker/dockerfile:1

# ---------- Base commune ----------
FROM node:22-alpine AS base
WORKDIR /app

# ---------- 1. Build : dépendances complètes + compilation TypeScript ----------
FROM base AS build
COPY package.json package-lock.json ./
COPY prisma ./prisma
RUN npm ci
COPY tsconfig.json tsconfig.build.json ./
COPY src ./src
RUN npm run build

# ---------- 2. Migrations : image ponctuelle qui applique le schéma puis s'arrête ----------
FROM build AS migrate
USER node
CMD ["node", "dist/db/migrate.js"]

# ---------- 3. Runtime : image finale, légère et sans root ----------
FROM base AS runtime
ENV NODE_ENV=production
COPY package.json package-lock.json ./
# npm n'est utile qu'à l'installation : on le retire de l'image finale
# (son tar embarqué est vulnérable, et moins d'outils = moins de surface d'attaque).
RUN npm ci --omit=dev --ignore-scripts && npm cache clean --force \
  && rm -rf /usr/local/lib/node_modules/npm /usr/local/lib/node_modules/corepack \
     /usr/local/bin/npm /usr/local/bin/npx /usr/local/bin/corepack
COPY --from=build /app/node_modules/.prisma ./node_modules/.prisma
COPY --from=build /app/dist ./dist
COPY public ./public

USER node
EXPOSE 8094
HEALTHCHECK --interval=30s --timeout=3s --start-period=20s --retries=3 \
  CMD wget -qO- "http://127.0.0.1:${PORT:-8094}/health" || exit 1

CMD ["node", "dist/server.js"]
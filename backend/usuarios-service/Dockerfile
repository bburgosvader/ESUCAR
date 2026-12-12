FROM node:22-alpine
WORKDIR /app
COPY package*.json ./
RUN npm ci --omit=dev
COPY src ./src
ENV PORT=3001 DB_FILE=/app/data/usuarios.db
EXPOSE 3001
CMD ["node", "--disable-warning=ExperimentalWarning", "src/server.js"]

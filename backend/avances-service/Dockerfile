FROM node:22-alpine
WORKDIR /app
COPY package*.json ./
RUN npm ci --omit=dev
COPY src ./src
ENV PORT=3002 DB_FILE=/app/data/avances.db
EXPOSE 3002
CMD ["node", "--disable-warning=ExperimentalWarning", "src/server.js"]

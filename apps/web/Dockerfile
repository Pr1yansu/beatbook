FROM node:24-alpine AS build
WORKDIR /build
COPY package.json package-lock.json ./
RUN npm ci --no-audit --no-fund
COPY . .
RUN npm run build

FROM node:24-alpine
ENV NODE_ENV=production HOSTNAME=0.0.0.0 PORT=3000
WORKDIR /app
COPY --from=build /build/public public
COPY --from=build /build/.next/standalone ./
COPY --from=build /build/.next/static .next/static
USER node
EXPOSE 3000
CMD ["node", "server.js"]

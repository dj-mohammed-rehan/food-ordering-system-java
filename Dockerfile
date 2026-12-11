# Java food ordering app: build with the JDK, run on a small JRE.
FROM eclipse-temurin:21-jdk AS builder
WORKDIR /app
COPY src ./src
RUN mkdir -p out && javac -d out src/*.java

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=builder /app/out ./out
COPY public ./public
ENV PORT=8080
EXPOSE 8080
CMD ["java", "-cp", "out", "FoodOrderingServer"]

FROM eclipse-temurin:21-jdk-alpine AS build
WORKDIR /app
COPY backend backend
RUN mkdir -p build/classes lib && find backend/src/main/java -name '*.java' > build/sources.txt && javac --release 21 -encoding UTF-8 -d build/classes @build/sources.txt
RUN wget -q https://repo.maven.apache.org/maven2/org/postgresql/postgresql/42.7.15/postgresql-42.7.15.jar -O lib/postgresql.jar

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
RUN addgroup -S campus && adduser -S campus -G campus && mkdir data && chown campus:campus data
COPY --from=build /app/build/classes build/classes
COPY --from=build /app/lib lib
COPY frontend frontend
COPY database database
USER campus
ENV PORT=8080
EXPOSE 8080
CMD ["java", "-cp", "build/classes:lib/*", "edu.campus.ApiServer"]


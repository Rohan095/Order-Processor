# multi-stage Dockerfile
FROM eclipse-temurin:17-jdk-jammy as build
WORKDIR /workspace
COPY pom.xml .
COPY src ./src
# Use local Maven if available in CI; else rely on mvn wrapper — but we'll run mvn externally in many dev setups
RUN apt-get update && apt-get install -y curl && rm -rf /var/lib/apt/lists/*
RUN curl -sL https://dlcdn.apache.org/maven/maven-3/3.9.12/binaries/apache-maven-3.9.12-bin.tar.gz -o /tmp/maven.tgz \
    && tar -xzf /tmp/maven.tgz -C /tmp
ENV MAVEN_HOME=/tmp/apache-maven-3.9.12
ENV PATH=$MAVEN_HOME/bin:$PATH
RUN mvn -q -DskipTests package

FROM eclipse-temurin:17-jre-jammy
WORKDIR /app
COPY --from=build /workspace/target/order-processor-1.0-SNAPSHOT.jar /app/app.jar
COPY src/main/resources/schema.sql /app/schema.sql
COPY docker-entrypoint.sh /app/docker-entrypoint.sh
RUN chmod +x /app/docker-entrypoint.sh

# install postgres client so pg_isready and psql are available
RUN apt-get update && apt-get install -y postgresql-client && rm -rf /var/lib/apt/lists/*
EXPOSE 8085
ENTRYPOINT ["/app/docker-entrypoint.sh"]

# ==========================================
# Estágio 1: Build da aplicação (JDK 25)
# ==========================================
FROM eclipse-temurin:25-jdk AS builder

WORKDIR /build

COPY pom.xml mvnw ./
COPY .mvn .mvn/
RUN chmod +x ./mvnw

COPY src ./src

# Usa cache do repositório local Maven para builds rápidos e resilientes
RUN --mount=type=cache,target=/root/.m2 ./mvnw clean package -DskipTests

# ==========================================
# Estágio 2: Runtime leve (JRE 25)
# ==========================================
FROM eclipse-temurin:25-jre

WORKDIR /app

# Cria usuário não-root e diretório gravável de manuais por segurança
RUN useradd -m -u 1001 adkuser && \
    mkdir -p /app/storage/manuals && \
    chown -R adkuser:adkuser /app

# Copia as skills carregadas pelo Google ADK LocalSkillSource em runtime
COPY --chown=adkuser:adkuser skills ./skills

# Copia o executável gerado
COPY --from=builder --chown=adkuser:adkuser /build/target/identidade-visual-0.0.1-SNAPSHOT.jar app.jar

USER adkuser

# Variáveis de ambiente padrão
ENV SERVER_PORT=8080 \
    APP_SKILLS_PATH=/app/skills \
    APP_STORAGE_PATH=/app/storage/manuals \
    JAVA_OPTS="-XX:+UseZGC -Xmx512m -Xms256m"

EXPOSE 8080

HEALTHCHECK --interval=30s --timeout=5s --start-period=20s --retries=3 \
    CMD ["sh", "-c", "curl -fsS http://localhost:${SERVER_PORT:-8080}/actuator/health/liveness || exit 1"]

ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]

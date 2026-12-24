# 1) compilação na arquitetura de quem compila: o jar é igual em x86 e Arm
FROM --platform=$BUILDPLATFORM maven:3.9-eclipse-temurin-21 AS compilacao
WORKDIR /src
COPY pom.xml .
RUN mvn -B -ntp dependency:go-offline
COPY src src
RUN mvn -B -ntp package -DskipTests \
 && java -Djarmode=tools -jar target/ariel-*.jar extract --layers --launcher --destination /camadas

# 2) execução: só JRE, sem root, camadas da menos para a mais mutável
FROM eclipse-temurin:21-jre
RUN useradd --system --uid 1001 ariel
USER ariel
WORKDIR /app
COPY --from=compilacao /camadas/dependencies/ ./
COPY --from=compilacao /camadas/spring-boot-loader/ ./
COPY --from=compilacao /camadas/snapshot-dependencies/ ./
COPY --from=compilacao /camadas/application/ ./
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=70"
EXPOSE 8080
ENTRYPOINT ["java", "org.springframework.boot.loader.launch.JarLauncher"]

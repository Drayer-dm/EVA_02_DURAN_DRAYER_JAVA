# =====================================================================
#  Imagen de producción de la app (Render)
# ---------------------------------------------------------------------
#  Dos etapas: la primera compila con Maven y la segunda solo lleva el
#  JRE y el .jar (imagen más chica y sin herramientas de compilación).
#  Las pruebas NO corren aquí: necesitan las BD locales; se ejecutan con
#  "mvn test" antes de subir los cambios.
#  Ninguna clave va en la imagen: llegan como variables de entorno.
# =====================================================================

# ---- Etapa 1: compilar ----
FROM maven:3.9-eclipse-temurin-21 AS compilacion
WORKDIR /app
# Primero solo el pom: Docker reutiliza las dependencias descargadas
# mientras el pom no cambie (compilaciones más rápidas).
COPY pom.xml .
RUN mvn -B -q dependency:go-offline
COPY src ./src
RUN mvn -B -q -DskipTests package && cp target/practicas-*.jar app.jar

# ---- Etapa 2: ejecutar ----
FROM eclipse-temurin:21-jre
WORKDIR /app

# Usuario sin privilegios: si alguien comprometiera la app, no sería root
RUN groupadd --system app && useradd --system --gid app --no-create-home app
COPY --from=compilacion /app/app.jar app.jar
USER app

# Memoria ajustada al plan gratuito de Render (512 MB) y hora de Chile:
# Java trabaja en hora local y Hibernate guarda en UTC (como en desarrollo).
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=55 -XX:MaxMetaspaceSize=160m -XX:ReservedCodeCacheSize=48m -XX:+UseSerialGC -Xss512k -XX:TieredStopAtLevel=1 -Duser.timezone=America/Santiago"

# Render entrega el puerto en la variable PORT (application.properties la lee)
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]

FROM eclipse-temurin:21-jdk-alpine AS base

RUN apk add --no-cache wget bash

WORKDIR /minecraft

# Pobieranie Paper 1.21.11 — osobna warstwa, invalidowana tylko przy zmianie URL
RUN wget -O paper.jar https://fill-data.papermc.io/v1/objects/7a6774a582b1c24328b779854f43f2d3ac3bd2daeb5cedbbd1074f0871635a18/paper-1.21.11-128.jar

RUN echo "eula=true" > eula.txt

FROM base

# Plugin kopiowany jako ostatni krok — zmiana JARa nie invaliduje warstw powyżej
COPY target/advancedclaims-1.0-SNAPSHOT.jar plugins/AdvancedClaims.jar

EXPOSE 25565

CMD ["java", "-Xmx2G", "-Xms2G", "-jar", "paper.jar", "nogui"]

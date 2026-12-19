# syntax=docker/dockerfile:1
#
# Build and test image for the Java client. The host needs only Docker — no
# JDK, no Maven, no ~/.m2.
#
# Java 25 is the current LTS. The Maven image carries the matching Temurin JDK.
FROM maven:3.9-eclipse-temurin-25

WORKDIR /src

# Dependency layer first: resolve the POM alone so a source edit does not
# re-download the world. `-B` keeps the log readable in CI.
COPY pom.xml ./
RUN mvn -B -q org.apache.maven.plugins:maven-dependency-plugin:3.11.0:go-offline

COPY . .

# Compile, then test. Surefire fails the build on any failing test.
RUN mvn -B -q verify

CMD ["mvn", "-B", "test"]

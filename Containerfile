FROM docker.io/library/amazoncorretto:27-alpine AS build
RUN apk add --no-cache maven
WORKDIR /app
COPY pom.xml pom.xml
COPY spec/schema.sql spec/schema.sql
COPY src src
RUN mvn clean package -ntp -q

FROM docker.io/library/amazoncorretto:27-alpine
WORKDIR /app
COPY --from=build /app/target/morning-coffee.jar app.jar
RUN addgroup -S -g 10001 morningcoffee \
    && adduser -S -D -H -u 10001 -G morningcoffee morningcoffee
USER morningcoffee:morningcoffee
ENTRYPOINT ["java", "--enable-native-access=ALL-UNNAMED", "-jar", "app.jar"]

# My Blog Backend

Бэкенд приложения-блога, разрабатываемый в рамках третьего и четвертого спринта

# Стэк
Java 21, Spring Boot 3.5.16, Spring JDBC, H2, Maven, встроенный Tomcat, JUnit 5 и MockMvc

## Сборка и запуск

./mvnw clean package
java -jar target/my-blog-back-app-0.0.1-SNAPSHOT.jar

## БД

База данных H2 инициализируется автоматически при запуске

## Тестирование

1. В терминале ./gradlew test

Для интеграционных тестов используется H2 in-memory и кеширование Spring-контекстов
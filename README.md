# My Blog Backend

Бэкенд приложения-блога, разрабатываемый в рамках третьего спринта

Проект предполагает реализацию REST API для управления постами и комментариями

# Стэк

Java 21, Spring Framework 6, Spring JDBC, H2, Gradle, Tomcat 10.1, JUnit 5, MockMvc

## Сборка и запуск

1. В терминале ./gradlew clean build 
2. Скопировать build/libs/ROOT.war в папку webapps Tomcat
3. Запустить Tomcat
4. Запустить фронтенд docker compose up -d

## БД

База данных H2 инициализируется автоматически при запуске

## Тестирование

1. В терминале ./gradlew test

Для интеграционных тестов используется H2 in-memory и кеширование Spring-контекстов
package ru.yandex.practicum.config;

import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.annotation.EnableTransactionManagement;

@Configuration
@EnableTransactionManagement
@Import(DatabaseConfig.class)
@ComponentScan(basePackages = {
        "ru.yandex.practicum.repository",
        "ru.yandex.practicum.service"
})
public class AppConfig {
}

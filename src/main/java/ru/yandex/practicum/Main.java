package ru.yandex.practicum;

import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;
import ru.yandex.practicum.config.DatabaseConfig;

import javax.sql.DataSource;

public class Main {
    public static void main(String[] args) {
        try (var context = new AnnotationConfigApplicationContext(DatabaseConfig.class)) {
            var dataSource = context.getBean(DataSource.class);
            var jdbcTemplate = new JdbcTemplate(dataSource);

            System.out.printf("""
                            Posts: %d
                            Comments: %d
                            """,
                    jdbcTemplate.queryForObject("SELECT COUNT(*) FROM SOCIAL_POSTS", Long.class),
                    jdbcTemplate.queryForObject("SELECT COUNT(*) FROM COMMENTS", Long.class)
            );
        }
    }
}

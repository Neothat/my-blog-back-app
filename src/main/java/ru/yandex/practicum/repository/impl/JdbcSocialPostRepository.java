package ru.yandex.practicum.repository.impl;

import lombok.RequiredArgsConstructor;
import org.springframework.dao.support.DataAccessUtils;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import ru.yandex.practicum.model.SocialPost;
import ru.yandex.practicum.repository.SocialPostRepository;

import java.sql.PreparedStatement;
import java.util.*;

@Repository
@RequiredArgsConstructor
public class JdbcSocialPostRepository implements SocialPostRepository {

    private final JdbcTemplate jdbcTemplate;

    @Override
    public List<SocialPost> findAll(String query, String[] tags, int offset, int limit) {
        List<Object> params = new ArrayList<>();

        String sql = """
                SELECT ID, TITLE, TEXT, TAGS, LIKES_COUNT
                FROM SOCIAL_POSTS
                %s
                ORDER BY ID DESC
                LIMIT ? OFFSET ?
                """.formatted(buildSearchCondition(query, tags, params));

        params.add(limit);
        params.add(offset);

        return jdbcTemplate.query(sql, socialPostRowMapper, params.toArray());
    }

    @Override
    public int count(String query, String[] tags) {
        List<Object> params = new ArrayList<>();

        String sql = "SELECT COUNT(*) FROM SOCIAL_POSTS %s".formatted(buildSearchCondition(query, tags, params));

        return Objects.requireNonNull(jdbcTemplate.queryForObject(sql, Integer.class, params.toArray()));
    }

    @Override
    public Optional<SocialPost> findById(Long id) {
        return DataAccessUtils.optionalResult(jdbcTemplate.query("SELECT ID, TITLE, TEXT, TAGS, LIKES_COUNT FROM SOCIAL_POSTS WHERE ID = ?",
                socialPostRowMapper, id));
    }

    @Override
    public boolean existsById(Long id) {
        String sql = "SELECT EXISTS (SELECT 1 FROM SOCIAL_POSTS WHERE ID = ?)";
        return Boolean.TRUE.equals(jdbcTemplate.queryForObject(sql, Boolean.class, id));
    }

    @Override
    public SocialPost create(SocialPost socialPost) {
        String sql = "INSERT INTO SOCIAL_POSTS (TITLE, TEXT, TAGS) VALUES (?, ?, ?)";

        KeyHolder keyHolder = new GeneratedKeyHolder();

        jdbcTemplate.update(connection -> {
            PreparedStatement preparedStatement = connection.prepareStatement(sql, new String[]{"ID"});
            preparedStatement.setString(1, socialPost.getTitle());
            preparedStatement.setString(2, socialPost.getText());
            preparedStatement.setArray(3, connection.createArrayOf("VARCHAR", socialPost.getTags()));
            return preparedStatement;
        }, keyHolder);

        socialPost.setId(Objects.requireNonNull(keyHolder.getKey()).longValue());
        socialPost.setLikesCount(0);

        return socialPost;
    }

    @Override
    public boolean update(SocialPost socialPost) {
        String sql = "UPDATE SOCIAL_POSTS SET TITLE = ?, TEXT = ?, TAGS = ? WHERE ID = ?";

        return jdbcTemplate.update(connection -> {
            PreparedStatement preparedStatement = connection.prepareStatement(sql);
            preparedStatement.setString(1, socialPost.getTitle());
            preparedStatement.setString(2, socialPost.getText());
            preparedStatement.setArray(3, connection.createArrayOf("VARCHAR", socialPost.getTags()));
            preparedStatement.setLong(4, socialPost.getId());
            return preparedStatement;
        }) == 1;
    }

    @Override
    public boolean deleteById(Long id) {
        return jdbcTemplate.update("DELETE FROM SOCIAL_POSTS WHERE ID = ?", id) == 1;
    }

    @Override
    @Transactional
    public OptionalInt incrementLikes(Long id) {
        int updatedRows = jdbcTemplate.update("UPDATE SOCIAL_POSTS SET LIKES_COUNT = LIKES_COUNT + 1 WHERE ID = ?", id);

        if (updatedRows == 0) {
            return OptionalInt.empty();
        }

        Integer likesCount = jdbcTemplate.queryForObject("SELECT LIKES_COUNT FROM SOCIAL_POSTS WHERE ID = ?", Integer.class, id);
        return OptionalInt.of(Objects.requireNonNull(likesCount));
    }

    @Override
    public boolean saveImage(Long id, byte[] image) {
        return jdbcTemplate.update("UPDATE SOCIAL_POSTS SET IMAGE = ? WHERE ID = ?", image, id) == 1;
    }

    @Override
    public Optional<byte[]> findImageById(Long id) {
        return DataAccessUtils.optionalResult(jdbcTemplate.query("SELECT IMAGE FROM SOCIAL_POSTS WHERE ID = ? AND IMAGE IS NOT NULL",
                (resultSet, rowNum) -> resultSet.getBytes("IMAGE"), id));
    }

    private static final RowMapper<SocialPost> socialPostRowMapper = (resultSet, rowNum) -> {
        Object[] tags = (Object[]) resultSet.getArray("TAGS").getArray();

        return new SocialPost(
                resultSet.getLong("ID"),
                resultSet.getString("TITLE"),
                resultSet.getString("TEXT"),
                Arrays.copyOf(tags, tags.length, String[].class),
                resultSet.getInt("LIKES_COUNT")
        );
    };

    private String buildSearchCondition(String query, String[] tags, List<Object> params) {
        StringBuilder sql = new StringBuilder(" WHERE 1 = 1");

        if (query != null && !query.isBlank()) {
            String escapedQuery = query.replace("!", "!!")
                    .replace("%", "!%")
                    .replace("_", "!_");

            sql.append(" AND TITLE LIKE ? ESCAPE '!'");
            params.add("%" + escapedQuery + "%");
        }

        if (tags != null) {
            for (String tag : tags) {
                sql.append(" AND ARRAY_CONTAINS(TAGS, ?)");
                params.add(tag);
            }
        }

        return sql.toString();
    }
}
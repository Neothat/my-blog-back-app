package ru.yandex.practicum.repository.impl;

import lombok.RequiredArgsConstructor;
import org.springframework.dao.EmptyResultDataAccessException;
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
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class JdbcSocialPostRepository implements SocialPostRepository {

    private final JdbcTemplate jdbcTemplate;

    @Override
    public List<SocialPost> findAll() {
        return jdbcTemplate.query("SELECT ID, TITLE, TEXT, TAGS, LIKES_COUNT, IMAGE FROM SOCIAL_POSTS ORDER BY ID DESC", socialPostRowMapper);
    }

    @Override
    public Optional<SocialPost> findById(Long id) {
        return DataAccessUtils.optionalResult(jdbcTemplate.query("SELECT ID, TITLE, TEXT, TAGS, LIKES_COUNT, IMAGE FROM SOCIAL_POSTS WHERE ID = ?",
                socialPostRowMapper, id));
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
        socialPost.setImage(null);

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
    public int incrementLikes(Long id) {
        int updatedRows = jdbcTemplate.update("UPDATE SOCIAL_POSTS SET LIKES_COUNT = LIKES_COUNT + 1 WHERE ID = ?", id);

        if (updatedRows == 0) {
            throw new EmptyResultDataAccessException(1);
        }

        return Objects.requireNonNull(jdbcTemplate.queryForObject("SELECT LIKES_COUNT FROM SOCIAL_POSTS WHERE ID = ?", Integer.class, id));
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
                resultSet.getInt("LIKES_COUNT"),
                resultSet.getBytes("IMAGE")
        );
    };
}
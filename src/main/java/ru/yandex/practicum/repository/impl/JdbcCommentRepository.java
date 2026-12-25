package ru.yandex.practicum.repository.impl;

import lombok.RequiredArgsConstructor;
import org.springframework.dao.support.DataAccessUtils;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;
import ru.yandex.practicum.model.Comment;
import ru.yandex.practicum.repository.CommentRepository;

import java.sql.PreparedStatement;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class JdbcCommentRepository implements CommentRepository {

    private final JdbcTemplate jdbcTemplate;
    private final NamedParameterJdbcTemplate namedParameterJdbcTemplate;

    @Override
    public List<Comment> findAllByPostId(Long postId) {
        return jdbcTemplate.query("SELECT ID, POST_ID, TEXT FROM COMMENTS WHERE POST_ID = ?", commentRowMapper, postId);
    }

    @Override
    public Optional<Comment> findByPostIdAndId(Long postId, Long id) {
        return DataAccessUtils.optionalResult(jdbcTemplate.query("SELECT ID, POST_ID, TEXT FROM COMMENTS WHERE POST_ID = ? AND ID = ?",
                commentRowMapper, postId, id));
    }

    @Override
    public Comment create(Comment comment) {
        String sql = "INSERT INTO COMMENTS (POST_ID, TEXT) VALUES (?, ?)";

        KeyHolder keyHolder = new GeneratedKeyHolder();

        jdbcTemplate.update(connection -> {
            PreparedStatement preparedStatement = connection.prepareStatement(sql, new String[]{"ID"});
            preparedStatement.setLong(1, comment.getPostId());
            preparedStatement.setString(2, comment.getText());
            return preparedStatement;
        }, keyHolder);

        comment.setId(Objects.requireNonNull(keyHolder.getKey()).longValue());

        return comment;
    }

    @Override
    public boolean update(Comment comment) {
        return jdbcTemplate.update("UPDATE COMMENTS SET TEXT = ? WHERE ID = ? AND POST_ID = ?",
                comment.getText(), comment.getId(), comment.getPostId()) == 1;
    }

    @Override
    public boolean deleteByPostIdAndId(Long postId, Long id) {
        return jdbcTemplate.update("DELETE FROM COMMENTS WHERE ID = ? AND POST_ID = ?", id, postId) == 1;
    }

    @Override
    public int countByPostId(Long postId) {
        return Objects.requireNonNull(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM COMMENTS WHERE POST_ID = ?", Integer.class, postId));
    }

    @Override
    public Map<Long, Integer> countByPostIds(List<Long> postIds) {
        if (postIds.isEmpty()) {
            return Map.of();
        }

        String sql = """
                SELECT POST_ID, COUNT(*) AS COMMENTS_COUNT
                FROM COMMENTS
                WHERE POST_ID IN (:postIds)
                GROUP BY POST_ID
                """;

        Map<Long, Integer> counts = new HashMap<>();
        namedParameterJdbcTemplate.query(sql, Map.of("postIds", postIds), rs -> {
            counts.put(rs.getLong("POST_ID"), rs.getInt("COMMENTS_COUNT"));
        });
        return counts;
    }

    private final RowMapper<Comment> commentRowMapper = (resultSet, rowNum) -> {
        return new Comment(
                resultSet.getLong("ID"),
                resultSet.getLong("POST_ID"),
                resultSet.getString("TEXT")
        );
    };
}

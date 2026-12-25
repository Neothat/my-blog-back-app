package ru.yandex.practicum.repository;

import ru.yandex.practicum.model.Comment;

import java.util.List;
import java.util.Map;
import java.util.Optional;

public interface CommentRepository {

    List<Comment> findAllByPostId(Long postId);

    Optional<Comment> findByPostIdAndId(Long postId, Long id);

    Comment create(Comment comment);

    boolean update(Comment comment);

    boolean deleteByPostIdAndId(Long postId, Long id);

    int countByPostId(Long postId);

    Map<Long, Integer> countByPostIds(List<Long> postIds);
}

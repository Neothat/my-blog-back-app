package ru.yandex.practicum.repository.impl;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import ru.yandex.practicum.model.Comment;
import ru.yandex.practicum.model.SocialPost;
import ru.yandex.practicum.repository.CommentRepository;
import ru.yandex.practicum.repository.SocialPostRepository;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class JdbcCommentRepositoryTest {

    @Autowired
    private CommentRepository commentRepository;

    @Autowired
    private SocialPostRepository socialPostRepository;

    private Long postId;

    @BeforeEach
    void setUp() {
        postId = createPost();
    }

    @Test
    void findAllByPostId_shouldReturnOnlyCommentsOfPost() {
        Comment first = createComment(postId, "1 comment");
        Comment second = createComment(postId, "2 comment");
        createComment(createPost(), "Other comment");

        List<Comment> comments = commentRepository.findAllByPostId(postId);

        assertEquals(2, comments.size());
        assertTrue(comments.stream().allMatch(comment -> postId.equals(comment.getPostId())));
        assertTrue(comments.stream().anyMatch(comment -> first.getId().equals(comment.getId())));
        assertTrue(comments.stream().anyMatch(comment -> second.getId().equals(comment.getId())));
    }

    @Test
    void findAllByPostId_whenNoComments_shouldReturnEmptyList() {
        assertTrue(commentRepository.findAllByPostId(postId).isEmpty());
    }

    @Test
    void findByPostIdAndId_shouldReturnComment() {
        Comment comment = createComment(postId, "Comment");

        Comment result = commentRepository.findByPostIdAndId(postId, comment.getId()).orElseThrow();

        assertEquals(comment.getId(), result.getId());
        assertEquals(postId, result.getPostId());
        assertEquals(comment.getText(), result.getText());
    }

    @Test
    void findByPostIdAndId_whenPostIdMismatch_shouldReturnEmpty() {
        Comment comment = createComment(postId, "Comment");

        assertTrue(commentRepository.findByPostIdAndId(createPost(), comment.getId()).isEmpty());
    }

    @Test
    void create_shouldCreateComment() {
        Comment result = createComment(postId, "New comment");

        assertNotNull(result.getId());
        Comment savedComment = commentRepository.findByPostIdAndId(postId, result.getId()).orElseThrow();
        assertEquals(postId, savedComment.getPostId());
        assertEquals("New comment", savedComment.getText());
    }

    @Test
    void create_whenPostNotFound_shouldThrowException() {
        assertThrows(DataIntegrityViolationException.class, () -> createComment(-1L, "Comment"));
    }

    @Test
    void update_shouldUpdateComment() {
        Comment comment = createComment(postId, "Old text");
        comment.setText("New text");

        assertTrue(commentRepository.update(comment));

        Comment updatedComment = commentRepository.findByPostIdAndId(postId, comment.getId()).orElseThrow();
        assertEquals("New text", updatedComment.getText());
    }

    @Test
    void update_whenPostIdMismatch_shouldReturnFalse() {
        Comment comment = createComment(postId, "Old text");
        comment.setPostId(createPost());
        comment.setText("New text");

        assertFalse(commentRepository.update(comment));
        assertEquals("Old text", commentRepository.findByPostIdAndId(postId, comment.getId()).orElseThrow().getText());
    }

    @Test
    void deleteByPostIdAndId_shouldDeleteComment() {
        Comment comment = createComment(postId, "Comment");

        assertTrue(commentRepository.deleteByPostIdAndId(postId, comment.getId()));
        assertTrue(commentRepository.findByPostIdAndId(postId, comment.getId()).isEmpty());
    }

    @Test
    void deleteByPostIdAndId_whenPostIdMismatch_shouldReturnFalse() {
        Comment comment = createComment(postId, "Comment");

        assertFalse(commentRepository.deleteByPostIdAndId(createPost(), comment.getId()));
        assertTrue(commentRepository.findByPostIdAndId(postId, comment.getId()).isPresent());
    }

    @Test
    void countByPostIds_shouldGroupOnlyRequestedPosts() {
        Long secondId = createPost();
        createComment(postId, "First");
        createComment(postId, "Second");
        createComment(secondId, "Third");
        createComment(createPost(), "Outside the page");

        Map<Long, Integer> counts = commentRepository.countByPostIds(List.of(postId, secondId));

        assertEquals(Map.of(postId, 2, secondId, 1), counts);
    }

    @Test
    void countByPostId_shouldCountOnlyCommentsOfPost() {
        createComment(postId, "1 comment");
        createComment(postId, "2 comment");
        createComment(createPost(), "Other comment");

        assertEquals(2, commentRepository.countByPostId(postId));
        assertEquals(0, commentRepository.countByPostId(-1L));
    }

    private Long createPost() {
        return socialPostRepository.create(new SocialPost(null, "Post", "Text", new String[]{"java"}, 0)).getId();
    }

    private Comment createComment(Long id, String text) {
        return commentRepository.create(new Comment(null, id, text));
    }
}
package ru.yandex.practicum.service.impl;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.transaction.annotation.Transactional;
import ru.yandex.practicum.config.AppConfig;
import ru.yandex.practicum.dto.request.CreateCommentRequestDto;
import ru.yandex.practicum.dto.request.UpdateCommentRequestDto;
import ru.yandex.practicum.dto.response.CommentResponseDto;
import ru.yandex.practicum.model.Comment;
import ru.yandex.practicum.model.SocialPost;
import ru.yandex.practicum.repository.CommentRepository;
import ru.yandex.practicum.repository.SocialPostRepository;
import ru.yandex.practicum.service.CommentService;

import java.util.List;
import java.util.NoSuchElementException;

import static org.junit.jupiter.api.Assertions.*;

@SpringJUnitConfig(AppConfig.class)
@TestPropertySource("classpath:application-test.properties")
@Transactional
class CommentServiceImplTest {

    @Autowired
    private CommentService commentService;

    @Autowired
    private CommentRepository commentRepository;

    @Autowired
    private SocialPostRepository socialPostRepository;

    private Long postId;

    @BeforeEach
    void setUp() {
        SocialPost post = new SocialPost(null, "Post", "Text", new String[]{"java"}, 0, null);

        postId = socialPostRepository.create(post).getId();
    }

    @Test
    void findAllByPostId_shouldReturnComments() {
        createComment("1 comment");
        createComment("2 comment");

        List<CommentResponseDto> comments = commentService.findAllByPostId(postId);

        assertEquals(2, comments.size());
        assertTrue(comments.stream().allMatch(comment -> postId.equals(comment.postId())));
        assertTrue(comments.stream().anyMatch(comment -> "1 comment".equals(comment.text())));
        assertTrue(comments.stream().anyMatch(comment -> "2 comment".equals(comment.text())));
    }

    @Test
    void findAllByPostId_whenNoComments_shouldReturnEmptyList() {
        List<CommentResponseDto> comments = commentService.findAllByPostId(postId);

        assertTrue(comments.isEmpty());
    }

    @Test
    void findByPostIdAndId_shouldReturnComment() {
        Comment comment = createComment("Comment");

        CommentResponseDto result = commentService.findByPostIdAndId(postId, comment.getId());

        assertEquals(comment.getId(), result.id());
        assertEquals(postId, result.postId());
        assertEquals("Comment", result.text());
    }

    @Test
    void create_shouldCreateComment() {
        CreateCommentRequestDto dto = new CreateCommentRequestDto("New comment", postId);

        CommentResponseDto result = commentService.create(postId, dto);

        assertNotNull(result.id());
        assertEquals(postId, result.postId());
        assertEquals(dto.text(), result.text());
        Comment savedComment = commentRepository.findByPostIdAndId(postId, result.id()).orElseThrow();
        assertEquals(dto.text(), savedComment.getText());
    }

    @Test
    void update_shouldUpdateComment() {
        Comment comment = createComment("Old text");
        UpdateCommentRequestDto dto = new UpdateCommentRequestDto(comment.getId(), "Update text", postId);

        CommentResponseDto result = commentService.update(postId, comment.getId(), dto);

        assertEquals(comment.getId(), result.id());
        assertEquals(postId, result.postId());
        assertEquals("Update text", result.text());
        Comment updatedComment = commentRepository.findByPostIdAndId(postId, comment.getId()).orElseThrow();
        assertEquals("Update text", updatedComment.getText());
    }

    @Test
    void deleteByPostIdAndId_shouldDeleteComment() {
        Comment comment = createComment("Comment");

        commentService.deleteByPostIdAndId(postId, comment.getId());

        assertTrue(commentRepository.findByPostIdAndId(postId, comment.getId()).isEmpty());
    }

    @Test
    void create_whenPostIdsMismatch_shouldThrowException() {
        CreateCommentRequestDto dto = new CreateCommentRequestDto("New comment", -1L);

        assertThrows(IllegalArgumentException.class, () -> commentService.create(postId, dto));
    }

    @Test
    void create_whenPostNotFound_shouldThrowException() {
        CreateCommentRequestDto dto = new CreateCommentRequestDto("New comment", -1L);

        assertThrows(NoSuchElementException.class, () -> commentService.create(-1L, dto));
    }

    @Test
    void findByPostIdAndId_whenCommentNotFound_shouldThrowException() {
        assertThrows(NoSuchElementException.class, () -> commentService.findByPostIdAndId(postId, -1L));
    }

    @Test
    void update_whenCommentIdsMismatch_shouldThrowException() {
        Comment comment = createComment("Old text");

        UpdateCommentRequestDto dto = new UpdateCommentRequestDto(-1L, "New text", postId);

        assertThrows(IllegalArgumentException.class, () -> commentService.update(postId, comment.getId(), dto));
    }

    @Test
    void deleteByPostIdAndId_whenCommentNotFound_shouldThrowException() {
        assertThrows(NoSuchElementException.class, () -> commentService.deleteByPostIdAndId(postId, -1L));
    }

    private Comment createComment(String text) {
        return commentRepository.create(new Comment(null, postId, text));
    }
}
package ru.yandex.practicum.service.impl;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import ru.yandex.practicum.dto.request.CreatePostRequestDto;
import ru.yandex.practicum.dto.request.UpdatePostRequestDto;
import ru.yandex.practicum.dto.response.PostPageResponseDto;
import ru.yandex.practicum.dto.response.PostResponseDto;
import ru.yandex.practicum.model.Comment;
import ru.yandex.practicum.model.SocialPost;
import ru.yandex.practicum.repository.CommentRepository;
import ru.yandex.practicum.repository.SocialPostRepository;
import ru.yandex.practicum.service.SocialPostService;

import java.util.NoSuchElementException;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class SocialPostServiceImplTest {

    @Autowired
    private SocialPostService socialPostService;

    @Autowired
    private SocialPostRepository socialPostRepository;

    @Autowired
    private CommentRepository commentRepository;

    @Test
    void findAll_shouldReturnPostsWithPagination() {
        SocialPost first = createPost("First", "Text", "java");
        SocialPost second = createPost("Second", "Text", "java");
        SocialPost third = createPost("Third", "Text", "spring");

        PostPageResponseDto firstPage = socialPostService.findAll("", 1, 2);
        PostPageResponseDto secondPage = socialPostService.findAll("", 2, 2);

        assertEquals(2, firstPage.posts().size());
        assertEquals(third.getId(), firstPage.posts().get(0).id());
        assertEquals(second.getId(), firstPage.posts().get(1).id());
        assertFalse(firstPage.hasPrev());
        assertTrue(firstPage.hasNext());
        assertEquals(2, firstPage.lastPage());
        assertEquals(1, secondPage.posts().size());
        assertEquals(first.getId(), secondPage.posts().getFirst().id());
        assertTrue(secondPage.hasPrev());
        assertFalse(secondPage.hasNext());
        assertEquals(2, secondPage.lastPage());
    }

    @ParameterizedTest
    @CsvSource({"spring, 3", "#java, 3", "#java #web, 1", "Spring #java Framework #web, 1", "#web #missing, 0", "missing, 0"})
    void findAll_shouldFilterPosts(String search, int expectedCount) {
        createPost("Spring Framework", "Text", "java", "web");
        createPost("Spring MVC", "Text", "java");
        createPost("Spring Data", "Text", "database");
        createPost("Java Core", "Text", "java");

        PostPageResponseDto result = socialPostService.findAll(search, 1, 10);

        assertEquals(expectedCount, result.posts().size());
        assertEquals(1, result.lastPage());
        assertFalse(result.hasNext());
        if (expectedCount == 1) {
            assertEquals("Spring Framework", result.posts().getFirst().title());
        }
    }

    @Test
    void findAll_shouldPaginateFilteredPosts() {
        createPost("Spring MVC", "Text", "spring");
        SocialPost matching = createPost("Spring Framework", "Text", "spring");
        createPost("Java", "Text", "java");

        PostPageResponseDto result = socialPostService.findAll("#spring", 1, 1);

        assertEquals(1, result.posts().size());
        assertEquals(matching.getId(), result.posts().getFirst().id());
        assertEquals(2, result.lastPage());
        assertTrue(result.hasNext());
    }

    @Test
    void findAll_whenNoPosts_shouldReturnEmptyPage() {
        PostPageResponseDto result = socialPostService.findAll("", 1, 5);

        assertTrue(result.posts().isEmpty());
        assertFalse(result.hasPrev());
        assertFalse(result.hasNext());
        assertEquals(1, result.lastPage());
    }

    @Test
    void findAll_shouldReturnZeroForPostsWithoutComments() {
        SocialPost first = createPost("First", "Text");
        createPost("Second", "Text");
        commentRepository.create(new Comment(null, first.getId(), "Comment"));

        PostPageResponseDto page = socialPostService.findAll("", 1, 5);

        assertEquals(0, page.posts().get(0).commentsCount());
        assertEquals(1, page.posts().get(1).commentsCount());
    }

    @Test
    void findAll_shouldTruncateTextAndCountComments() {
        SocialPost post = createPost("Post", "a".repeat(150), "java");
        commentRepository.create(new Comment(null, post.getId(), "Comment"));

        PostResponseDto result = socialPostService.findAll("", 1, 5).posts().getFirst();

        assertEquals("a".repeat(128) + "…", result.text());
        assertEquals(1, result.commentsCount());
    }

    @ParameterizedTest
    @CsvSource({"0, 5", "1, 0", "-1, 5", "1, -1"})
    void findAll_whenInvalidPagination_shouldThrowException(int pageNumber, int pageSize) {
        assertThrows(IllegalArgumentException.class, () -> socialPostService.findAll("", pageNumber, pageSize));
    }

    @Test
    void findById_shouldReturnFullPost() {
        SocialPost post = createPost("Post", "a".repeat(150), "java");
        commentRepository.create(new Comment(null, post.getId(), "Comment"));
        socialPostRepository.incrementLikes(post.getId());

        PostResponseDto result = socialPostService.findById(post.getId());

        assertEquals(post.getId(), result.id());
        assertEquals(post.getTitle(), result.title());
        assertEquals(post.getText(), result.text());
        assertArrayEquals(post.getTags(), result.tags());
        assertEquals(1, result.likesCount());
        assertEquals(1, result.commentsCount());
    }

    @Test
    void findById_whenPostNotFound_shouldThrowException() {
        assertThrows(NoSuchElementException.class, () -> socialPostService.findById(-1L));
    }

    @Test
    void create_shouldCreatePost() {
        CreatePostRequestDto dto = new CreatePostRequestDto("New post", "Text", new String[]{"java", "spring"});

        PostResponseDto result = socialPostService.create(dto);

        assertNotNull(result.id());
        assertEquals(dto.title(), result.title());
        assertEquals(dto.text(), result.text());
        assertArrayEquals(dto.tags(), result.tags());
        assertEquals(0, result.likesCount());
        assertEquals(0, result.commentsCount());

        SocialPost savedPost = socialPostRepository.findById(result.id()).orElseThrow();
        assertEquals(dto.title(), savedPost.getTitle());
        assertEquals(dto.text(), savedPost.getText());
        assertArrayEquals(dto.tags(), savedPost.getTags());
    }

    @Test
    void create_whenTagsNull_shouldUseEmptyArray() {
        CreatePostRequestDto dto = new CreatePostRequestDto("Post", "Text", null);

        PostResponseDto result = socialPostService.create(dto);

        assertArrayEquals(new String[0], result.tags());
        assertArrayEquals(new String[0], socialPostRepository.findById(result.id()).orElseThrow().getTags());
    }

    @Test
    void update_shouldUpdatePostWithoutChangingLikesAndImage() {
        SocialPost post = createPost("Old title", "Old text", "java");
        byte[] image = {1, 2, 3};
        socialPostRepository.saveImage(post.getId(), image);
        socialPostRepository.incrementLikes(post.getId());
        commentRepository.create(new Comment(null, post.getId(), "Comment"));
        UpdatePostRequestDto dto = new UpdatePostRequestDto(post.getId(), "New title", "New text", new String[]{"spring"});

        PostResponseDto result = socialPostService.update(post.getId(), dto);

        assertEquals(post.getId(), result.id());
        assertEquals(dto.title(), result.title());
        assertEquals(dto.text(), result.text());
        assertArrayEquals(dto.tags(), result.tags());
        assertEquals(1, result.likesCount());
        assertEquals(1, result.commentsCount());

        SocialPost updatedPost = socialPostRepository.findById(post.getId()).orElseThrow();
        assertEquals(dto.title(), updatedPost.getTitle());
        assertEquals(dto.text(), updatedPost.getText());
        assertArrayEquals(dto.tags(), updatedPost.getTags());
        assertEquals(1, updatedPost.getLikesCount());
        assertArrayEquals(image, socialPostRepository.findImageById(post.getId()).orElseThrow());
    }

    @Test
    void update_whenTagsNull_shouldUseEmptyArray() {
        SocialPost post = createPost("Post", "Text", "java");
        UpdatePostRequestDto dto = new UpdatePostRequestDto(post.getId(), "Post", "Text", null);

        PostResponseDto result = socialPostService.update(post.getId(), dto);

        assertArrayEquals(new String[0], result.tags());
        assertArrayEquals(new String[0], socialPostRepository.findById(post.getId()).orElseThrow().getTags());
    }

    @Test
    void update_whenIdsMismatch_shouldThrowException() {
        SocialPost post = createPost("Post", "Text");
        UpdatePostRequestDto dto = new UpdatePostRequestDto(-1L, "Post", "Text", new String[0]);

        assertThrows(IllegalArgumentException.class, () -> socialPostService.update(post.getId(), dto));
    }

    @Test
    void update_whenPostNotFound_shouldThrowException() {
        UpdatePostRequestDto dto = new UpdatePostRequestDto(-1L, "Post", "Text", new String[0]);

        assertThrows(NoSuchElementException.class, () -> socialPostService.update(-1L, dto));
    }

    @Test
    void deleteById_shouldDeletePostWithComments() {
        SocialPost post = createPost("Post", "Text");
        commentRepository.create(new Comment(null, post.getId(), "Comment"));

        socialPostService.deleteById(post.getId());

        assertTrue(socialPostRepository.findById(post.getId()).isEmpty());
        assertEquals(0, commentRepository.countByPostId(post.getId()));
    }

    @Test
    void deleteById_whenPostNotFound_shouldThrowException() {
        assertThrows(NoSuchElementException.class, () -> socialPostService.deleteById(-1L));
    }

    @Test
    void incrementLikes_shouldIncrementLikes() {
        SocialPost post = createPost("Post", "Text");

        assertEquals(1, socialPostService.incrementLikes(post.getId()));
        assertEquals(2, socialPostService.incrementLikes(post.getId()));
        assertEquals(2, socialPostRepository.findById(post.getId()).orElseThrow().getLikesCount());
    }

    @Test
    void incrementLikes_whenPostNotFound_shouldThrowException() {
        assertThrows(NoSuchElementException.class, () -> socialPostService.incrementLikes(-1L));
    }

    @Test
    void saveImage_shouldSaveImage() {
        SocialPost post = createPost("Post", "Text");
        byte[] image = {1, 2, 3};

        socialPostService.saveImage(post.getId(), image);

        assertArrayEquals(image, socialPostRepository.findImageById(post.getId()).orElseThrow());
    }

    @Test
    void saveImage_whenPostNotFound_shouldThrowException() {
        assertThrows(NoSuchElementException.class, () -> socialPostService.saveImage(-1L, new byte[]{1}));
    }

    @Test
    void findImageById_shouldReturnImage() {
        SocialPost post = createPost("Post", "Text");
        byte[] image = {1, 2, 3};
        socialPostRepository.saveImage(post.getId(), image);

        assertArrayEquals(image, socialPostService.findImageById(post.getId()));
    }

    @Test
    void findImageById_whenNoImage_shouldThrowException() {
        SocialPost post = createPost("Post", "Text");

        assertThrows(NoSuchElementException.class, () -> socialPostService.findImageById(post.getId()));
    }

    private SocialPost createPost(String title, String text, String... tags) {
        return socialPostRepository.create(new SocialPost(null, title, text, tags, 0));
    }
}
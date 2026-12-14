package ru.yandex.practicum.repository.impl;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.transaction.annotation.Transactional;
import ru.yandex.practicum.config.AppConfig;
import ru.yandex.practicum.model.Comment;
import ru.yandex.practicum.model.SocialPost;
import ru.yandex.practicum.repository.CommentRepository;
import ru.yandex.practicum.repository.SocialPostRepository;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringJUnitConfig(AppConfig.class)
@TestPropertySource("classpath:application-test.properties")
@Transactional
class JdbcSocialPostRepositoryTest {

    @Autowired
    private SocialPostRepository socialPostRepository;

    @Autowired
    private CommentRepository commentRepository;

    @Test
    void findAll_shouldReturnPostsWithLimitAndOffset() {
        SocialPost first = createPost("First", "java");
        SocialPost second = createPost("Second", "spring");
        SocialPost third = createPost("Third", "java");

        List<SocialPost> firstPage = socialPostRepository.findAll("", new String[0], 0, 2);
        List<SocialPost> secondPage = socialPostRepository.findAll("", new String[0], 2, 2);

        assertEquals(List.of(third.getId(), second.getId()), firstPage.stream().map(SocialPost::getId).toList());
        assertEquals(List.of(first.getId()), secondPage.stream().map(SocialPost::getId).toList());
    }

    @Test
    void findAll_shouldFilterByTitle() {
        SocialPost post = createPost("Spring Framework", "java");
        createPost("Java Core", "java");

        List<SocialPost> result = socialPostRepository.findAll("spring", new String[0], 0, 10);

        assertEquals(1, result.size());
        assertEquals(post.getId(), result.getFirst().getId());
    }

    @Test
    void findAll_shouldTreatLikeSpecialCharactersAsLiterals() {
        SocialPost post = createPost("Report 100%_ready!", "java");
        createPost("Report 100Xready", "java");
        String[] tags = new String[0];

        for (String query : List.of("%", "_", "!", "100%_ready")) {
            List<SocialPost> result = socialPostRepository.findAll(query, tags, 0, 10);

            assertEquals(1, result.size(), query);
            assertEquals(post.getId(), result.getFirst().getId(), query);
            assertEquals(1, socialPostRepository.count(query, tags), query);
        }
    }

    @Test
    void findAll_shouldFilterByAllTagsAndTitle() {
        SocialPost post = createPost("Spring Framework", "java", "web");
        createPost("Spring Data", "java");
        createPost("Other", "java", "web");
        createPost("Spring MVC", "web");

        List<SocialPost> result = socialPostRepository.findAll("Spring", new String[]{"java", "web"}, 0, 10);

        assertEquals(1, result.size());
        assertEquals(post.getId(), result.getFirst().getId());
    }

    @Test
    void count_shouldCountOnlyMatchingPosts() {
        createPost("Spring Framework", "java", "web");
        createPost("Spring MVC", "java", "web");
        createPost("Spring Data", "java");
        createPost("Other", "java", "web");

        assertEquals(4, socialPostRepository.count("", new String[0]));
        assertEquals(2, socialPostRepository.count("Spring", new String[]{"java", "web"}));
        assertEquals(0, socialPostRepository.count("Missing", new String[0]));
    }

    @Test
    void findById_shouldReturnPost() {
        SocialPost post = createPost("Post", "java", "spring");

        SocialPost result = socialPostRepository.findById(post.getId()).orElseThrow();

        assertEquals(post.getId(), result.getId());
        assertEquals(post.getTitle(), result.getTitle());
        assertEquals(post.getText(), result.getText());
        assertArrayEquals(post.getTags(), result.getTags());
        assertEquals(0, result.getLikesCount());
        assertNull(result.getImage());
    }

    @Test
    void findById_whenPostNotFound_shouldReturnEmpty() {
        assertTrue(socialPostRepository.findById(-1L).isEmpty());
    }

    @Test
    void create_shouldCreatePost() {
        SocialPost post = createPost("Post", "java", "spring");

        assertNotNull(post.getId());
        SocialPost savedPost = socialPostRepository.findById(post.getId()).orElseThrow();
        assertEquals("Post", savedPost.getTitle());
        assertEquals("Text", savedPost.getText());
        assertArrayEquals(new String[]{"java", "spring"}, savedPost.getTags());
        assertEquals(0, savedPost.getLikesCount());
        assertNull(savedPost.getImage());
    }

    @Test
    void create_whenNoTags_shouldStoreEmptyArray() {
        SocialPost post = createPost("Post");

        assertArrayEquals(new String[0], socialPostRepository.findById(post.getId()).orElseThrow().getTags());
    }

    @Test
    void update_shouldUpdateOnlyTitleTextAndTags() {
        SocialPost post = createPost("Old title", "java");
        byte[] image = {1, 2, 3};
        socialPostRepository.saveImage(post.getId(), image);
        socialPostRepository.incrementLikes(post.getId());
        post.setTitle("New title");
        post.setText("New text");
        post.setTags(new String[]{"spring"});

        assertTrue(socialPostRepository.update(post));

        SocialPost updatedPost = socialPostRepository.findById(post.getId()).orElseThrow();
        assertEquals("New title", updatedPost.getTitle());
        assertEquals("New text", updatedPost.getText());
        assertArrayEquals(new String[]{"spring"}, updatedPost.getTags());
        assertEquals(1, updatedPost.getLikesCount());
        assertArrayEquals(image, updatedPost.getImage());
    }

    @Test
    void update_whenPostNotFound_shouldReturnFalse() {
        SocialPost post = new SocialPost(-1L, "Post", "Text", new String[0], 0, null);

        assertFalse(socialPostRepository.update(post));
    }

    @Test
    void deleteById_shouldDeletePostWithComments() {
        SocialPost post = createPost("Post");
        Comment comment = commentRepository.create(new Comment(null, post.getId(), "Comment"));

        assertTrue(socialPostRepository.deleteById(post.getId()));

        assertTrue(socialPostRepository.findById(post.getId()).isEmpty());
        assertTrue(commentRepository.findByPostIdAndId(post.getId(), comment.getId()).isEmpty());
    }

    @Test
    void deleteById_whenPostNotFound_shouldReturnFalse() {
        assertFalse(socialPostRepository.deleteById(-1L));
    }

    @Test
    void incrementLikes_shouldReturnNewCount() {
        SocialPost post = createPost("Post");

        assertEquals(1, socialPostRepository.incrementLikes(post.getId()));
        assertEquals(2, socialPostRepository.incrementLikes(post.getId()));
        assertEquals(2, socialPostRepository.findById(post.getId()).orElseThrow().getLikesCount());
    }

    @Test
    void incrementLikes_whenPostNotFound_shouldThrowException() {
        assertThrows(EmptyResultDataAccessException.class, () -> socialPostRepository.incrementLikes(-1L));
    }

    @Test
    void saveImage_shouldReplaceImage() {
        SocialPost post = createPost("Post");
        byte[] image = {1, 2, 3};
        byte[] newImage = {4, 5, 6};

        assertTrue(socialPostRepository.saveImage(post.getId(), image));
        assertTrue(socialPostRepository.saveImage(post.getId(), newImage));
        assertArrayEquals(newImage, socialPostRepository.findImageById(post.getId()).orElseThrow());
    }

    @Test
    void saveImage_whenPostNotFound_shouldReturnFalse() {
        assertFalse(socialPostRepository.saveImage(-1L, new byte[]{1}));
    }

    @Test
    void findImageById_whenImageMissing_shouldReturnEmpty() {
        SocialPost post = createPost("Post");

        assertTrue(socialPostRepository.findImageById(post.getId()).isEmpty());
        assertTrue(socialPostRepository.findImageById(-1L).isEmpty());
    }

    private SocialPost createPost(String title, String... tags) {
        return socialPostRepository.create(new SocialPost(null, title, "Text", tags, 0, null));
    }
}
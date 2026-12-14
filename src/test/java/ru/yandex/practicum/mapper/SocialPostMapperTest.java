package ru.yandex.practicum.mapper;

import org.junit.jupiter.api.Test;
import ru.yandex.practicum.dto.request.CreatePostRequestDto;
import ru.yandex.practicum.dto.request.UpdatePostRequestDto;
import ru.yandex.practicum.dto.response.PostResponseDto;
import ru.yandex.practicum.model.SocialPost;

import static org.junit.jupiter.api.Assertions.*;

class SocialPostMapperTest {

    @Test
    void toModel_shouldCreatePostWithoutIdLikesAndImage() {
        CreatePostRequestDto dto = new CreatePostRequestDto("Post", "Text", new String[]{"java"});

        SocialPost result = SocialPostMapper.toModel(dto);

        assertNull(result.getId());
        assertEquals(dto.title(), result.getTitle());
        assertEquals(dto.text(), result.getText());
        assertArrayEquals(dto.tags(), result.getTags());
        assertEquals(0, result.getLikesCount());
        assertNull(result.getImage());
    }

    @Test
    void updateModel_shouldPreserveIdLikesAndImage() {
        byte[] image = {1, 2, 3};
        SocialPost post = new SocialPost(1L, "Old title", "Old text", new String[]{"java"}, 5, image);
        UpdatePostRequestDto dto = new UpdatePostRequestDto(1L, "New title", "New text", new String[]{"spring"});

        SocialPostMapper.updateModel(post, dto);

        assertEquals(1L, post.getId());
        assertEquals(dto.title(), post.getTitle());
        assertEquals(dto.text(), post.getText());
        assertArrayEquals(dto.tags(), post.getTags());
        assertEquals(5, post.getLikesCount());
        assertArrayEquals(image, post.getImage());
    }

    @Test
    void toDto_shouldReturnFullText() {
        String text = "a".repeat(129);
        SocialPost post = new SocialPost(1L, "Post", text, new String[0], 5, null);

        PostResponseDto result = SocialPostMapper.toDto(post, 3);

        assertEquals(text, result.text());
        assertEquals(5, result.likesCount());
        assertEquals(3, result.commentsCount());
    }

    @Test
    void toSummaryDto_whenTextLongerThan128_shouldTruncateText() {
        SocialPost post = new SocialPost(1L, "Post", "a".repeat(129), new String[0], 0, null);

        PostResponseDto result = SocialPostMapper.toSummaryDto(post, 0);

        assertEquals("a".repeat(128) + "…", result.text());
    }

    @Test
    void toSummaryDto_whenTextExactly128_shouldKeepText() {
        String text = "a".repeat(128);
        SocialPost post = new SocialPost(1L, "Post", text, new String[0], 0, null);

        PostResponseDto result = SocialPostMapper.toSummaryDto(post, 0);

        assertEquals(text, result.text());
    }
}
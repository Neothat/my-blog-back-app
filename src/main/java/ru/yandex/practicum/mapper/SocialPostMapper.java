package ru.yandex.practicum.mapper;

import lombok.NoArgsConstructor;
import ru.yandex.practicum.dto.request.CreatePostRequestDto;
import ru.yandex.practicum.dto.request.UpdatePostRequestDto;
import ru.yandex.practicum.dto.response.PostResponseDto;
import ru.yandex.practicum.model.SocialPost;

@NoArgsConstructor
public final class SocialPostMapper {

    private static final int MAX_PREVIEW_LENGTH = 128;

    public static SocialPost toModel(CreatePostRequestDto dto) {
        return new SocialPost(null, dto.title(), dto.text(), dto.tags(), 0, null);
    }

    public static void updateModel(SocialPost post, UpdatePostRequestDto dto) {
        post.setTitle(dto.title());
        post.setText(dto.text());
        post.setTags(dto.tags());
    }

    public static PostResponseDto toDto(SocialPost post, int commentsCount) {
        return new PostResponseDto(post.getId(), post.getTitle(), post.getText(), post.getTags(), post.getLikesCount(), commentsCount);
    }

    public static PostResponseDto toSummaryDto(SocialPost post, int commentsCount) {
        return new PostResponseDto(post.getId(), post.getTitle(), truncateText(post.getText()), post.getTags(), post.getLikesCount(), commentsCount);
    }

    private static String truncateText(String text) {
        return text.length() > MAX_PREVIEW_LENGTH
                ? text.substring(0, MAX_PREVIEW_LENGTH) + "…"
                : text;
    }
}
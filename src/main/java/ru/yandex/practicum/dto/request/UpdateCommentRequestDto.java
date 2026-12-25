package ru.yandex.practicum.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record UpdateCommentRequestDto(
        @NotNull Long id,
        @NotBlank String text,
        @NotNull Long postId
) {
}
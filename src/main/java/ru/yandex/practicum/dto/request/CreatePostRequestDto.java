package ru.yandex.practicum.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreatePostRequestDto(
        @NotBlank @Size(max = 255) String title,
        @NotBlank String text,
        String[] tags
) {
}
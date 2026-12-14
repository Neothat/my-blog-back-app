package ru.yandex.practicum.dto.response;

public record PostResponseDto(Long id, String title, String text, String[] tags, int likesCount, int commentsCount) {
}
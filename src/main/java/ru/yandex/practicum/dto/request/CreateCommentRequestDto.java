package ru.yandex.practicum.dto.request;

public record CreateCommentRequestDto(String text, Long postId) {
}
package ru.yandex.practicum.dto.request;

public record UpdateCommentRequestDto(Long id, String text, Long postId) {
}
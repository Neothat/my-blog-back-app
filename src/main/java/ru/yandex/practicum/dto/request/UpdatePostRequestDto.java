package ru.yandex.practicum.dto.request;

public record UpdatePostRequestDto(Long id, String title, String text, String[] tags) {
}
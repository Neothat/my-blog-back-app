package ru.yandex.practicum.dto.request;

public record CreatePostRequestDto(String title, String text, String[] tags) {
}
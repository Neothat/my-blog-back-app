package ru.yandex.practicum.dto.response;

import java.util.List;

public record PostPageResponseDto(List<PostResponseDto> posts, boolean hasPrev, boolean hasNext, int lastPage) {
}
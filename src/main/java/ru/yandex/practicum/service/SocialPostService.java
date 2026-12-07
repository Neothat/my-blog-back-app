package ru.yandex.practicum.service;

import ru.yandex.practicum.dto.request.CreatePostRequestDto;
import ru.yandex.practicum.dto.request.UpdatePostRequestDto;
import ru.yandex.practicum.dto.response.PostPageResponseDto;
import ru.yandex.practicum.dto.response.PostResponseDto;

public interface SocialPostService {

    PostPageResponseDto findAll(String query, int pageNumber, int pageSize);

    PostResponseDto findById(Long id);

    PostResponseDto create(CreatePostRequestDto dto);

    PostResponseDto update(Long id, UpdatePostRequestDto dto);

    void deleteById(Long id);

    int incrementLikes(Long id);

    void saveImage(Long id, byte[] image);

    byte[] findImageById(Long id);
}

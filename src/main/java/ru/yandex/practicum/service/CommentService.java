package ru.yandex.practicum.service;

import ru.yandex.practicum.dto.request.CreateCommentRequestDto;
import ru.yandex.practicum.dto.request.UpdateCommentRequestDto;
import ru.yandex.practicum.dto.response.CommentResponseDto;

import java.util.List;

public interface CommentService {

    List<CommentResponseDto> findAllByPostId(Long postId);

    CommentResponseDto findByPostIdAndId(Long postId, Long id);

    CommentResponseDto create(Long postId, CreateCommentRequestDto dto);

    CommentResponseDto update(Long postId, Long id, UpdateCommentRequestDto dto);

    void deleteByPostIdAndId(Long postId, Long id);
}

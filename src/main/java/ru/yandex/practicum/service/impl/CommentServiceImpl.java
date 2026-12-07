package ru.yandex.practicum.service.impl;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import ru.yandex.practicum.dto.request.CreateCommentRequestDto;
import ru.yandex.practicum.dto.request.UpdateCommentRequestDto;
import ru.yandex.practicum.dto.response.CommentResponseDto;
import ru.yandex.practicum.mapper.CommentMapper;
import ru.yandex.practicum.model.Comment;
import ru.yandex.practicum.repository.CommentRepository;
import ru.yandex.practicum.repository.SocialPostRepository;
import ru.yandex.practicum.service.CommentService;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class CommentServiceImpl implements CommentService {

    private final CommentRepository commentRepository;
    private final SocialPostRepository socialPostRepository;

    @Override
    public List<CommentResponseDto> findAllByPostId(Long postId) {
        checkPostExists(postId);

        return commentRepository.findAllByPostId(postId).stream()
                .map(CommentMapper::toDto)
                .toList();
    }

    @Override
    public CommentResponseDto findByPostIdAndId(Long postId, Long id) {
        return CommentMapper.toDto(getCommentOrThrow(postId, id));
    }

    @Override
    public CommentResponseDto create(Long postId, CreateCommentRequestDto dto) {
        if (!Objects.equals(postId, dto.postId())) {
            throw new IllegalArgumentException("Не совпадают ID из URL и DTO: postId = %s, dto.postId = %s".formatted(postId, dto.postId()));
        }

        checkPostExists(postId);

        Comment comment = commentRepository.create(CommentMapper.toModel(dto));

        return CommentMapper.toDto(comment);
    }

    @Override
    public CommentResponseDto update(Long postId, Long id, UpdateCommentRequestDto dto) {
        if (!Objects.equals(postId, dto.postId()) || !Objects.equals(id, dto.id())) {
            throw new IllegalArgumentException("Не совпадают ID из URL и DTO");
        }

        Comment comment = getCommentOrThrow(postId, id);

        CommentMapper.updateModel(comment, dto);

        if (!commentRepository.update(comment)) {
            throw new NoSuchElementException("Не найден комментарий: postId = %s, id = %s".formatted(postId, id));
        }

        return CommentMapper.toDto(comment);
    }

    @Override
    public void deleteByPostIdAndId(Long postId, Long id) {
        if (!commentRepository.deleteByPostIdAndId(postId, id)) {
            throw new NoSuchElementException("Не найден комментарий: postId = %s, id = %s".formatted(postId, id));
        }
    }

    private void checkPostExists(Long postId) {
        if (socialPostRepository.findById(postId).isEmpty()) {
            throw new NoSuchElementException("Не найден пост с id = %s".formatted(postId));
        }
    }

    private Comment getCommentOrThrow(Long postId, Long id) {
        return commentRepository.findByPostIdAndId(postId, id)
                .orElseThrow(() -> new NoSuchElementException("Не найден комментарий: postId = %s, id = %s".formatted(postId, id)));
    }
}

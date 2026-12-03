package ru.yandex.practicum.mapper;

import lombok.NoArgsConstructor;
import ru.yandex.practicum.dto.request.CreateCommentRequestDto;
import ru.yandex.practicum.dto.request.UpdateCommentRequestDto;
import ru.yandex.practicum.dto.response.CommentResponseDto;
import ru.yandex.practicum.model.Comment;

@NoArgsConstructor
public final class CommentMapper {

    public static Comment toModel(CreateCommentRequestDto dto) {
        return new Comment(null, dto.postId(), dto.text());
    }

    public static void updateModel(Comment comment, UpdateCommentRequestDto dto) {
        comment.setText(dto.text());
    }

    public static CommentResponseDto toDto(Comment comment) {
        return new CommentResponseDto(comment.getId(), comment.getText(), comment.getPostId());
    }
}
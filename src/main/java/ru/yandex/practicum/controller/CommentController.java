package ru.yandex.practicum.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import ru.yandex.practicum.dto.request.CreateCommentRequestDto;
import ru.yandex.practicum.dto.request.UpdateCommentRequestDto;
import ru.yandex.practicum.dto.response.CommentResponseDto;
import ru.yandex.practicum.service.CommentService;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/posts/{postId}/comments")
public class CommentController {

    private final CommentService commentService;

    @GetMapping
    public List<CommentResponseDto> findAllByPostId(@PathVariable Long postId) {
        return commentService.findAllByPostId(postId);
    }

    @GetMapping("/{id}")
    public CommentResponseDto findByPostIdAndId(@PathVariable Long postId,
                                                @PathVariable Long id) {
        return commentService.findByPostIdAndId(postId, id);
    }

    @PostMapping
    public CommentResponseDto create(@PathVariable Long postId,
                                     @Valid @RequestBody CreateCommentRequestDto dto) {
        return commentService.create(postId, dto);
    }

    @PutMapping("/{id}")
    public CommentResponseDto update(@PathVariable Long postId,
                                     @PathVariable Long id,
                                     @Valid @RequestBody UpdateCommentRequestDto dto) {
        return commentService.update(postId, id, dto);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteByPostIdAndId(@PathVariable Long postId,
                                                    @PathVariable Long id) {
        commentService.deleteByPostIdAndId(postId, id);
        return ResponseEntity.ok().build();
    }
}
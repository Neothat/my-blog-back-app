package ru.yandex.practicum.service.impl;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.yandex.practicum.dto.request.CreatePostRequestDto;
import ru.yandex.practicum.dto.request.UpdatePostRequestDto;
import ru.yandex.practicum.dto.response.PostPageResponseDto;
import ru.yandex.practicum.dto.response.PostResponseDto;
import ru.yandex.practicum.mapper.SocialPostMapper;
import ru.yandex.practicum.model.SocialPost;
import ru.yandex.practicum.repository.CommentRepository;
import ru.yandex.practicum.repository.SocialPostRepository;
import ru.yandex.practicum.service.SocialPostService;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class SocialPostServiceImpl implements SocialPostService {

    private final SocialPostRepository socialPostRepository;
    private final CommentRepository commentRepository;

    @Override
    public PostPageResponseDto findAll(String search, int pageNumber, int pageSize) {
        if (pageNumber < 1 || pageSize < 1) {
            throw new IllegalArgumentException("Номер и размер страницы должны быть больше нуля");
        }

        long offset = (pageNumber - 1L) * pageSize;
        if (offset > Integer.MAX_VALUE) {
            throw new IllegalArgumentException("Смещение страницы превышает допустимое значение");
        }

        List<String> words = new ArrayList<>();
        List<String> tags = new ArrayList<>();

        if (search != null && !search.isBlank()) {
            for (String word : search.strip().split("\\s+")) {
                if (word.startsWith("#")) {
                    if (word.length() > 1) {
                        tags.add(word.substring(1));
                    }
                } else {
                    words.add(word);
                }
            }
        }

        String query = String.join(" ", words);
        String[] searchTags = tags.toArray(String[]::new);

        List<SocialPost> socialPosts = socialPostRepository.findAll(query, searchTags, (int) offset, pageSize);
        List<Long> postIds = socialPosts.stream().map(SocialPost::getId).toList();
        Map<Long, Integer> commentCounts = commentRepository.countByPostIds(postIds);

        List<PostResponseDto> socialPostsDetails = socialPosts.stream()
                .map(post -> SocialPostMapper.toSummaryDto(post, commentCounts.getOrDefault(post.getId(), 0)))
                .toList();

        int totalCount = socialPostRepository.count(query, searchTags);
        int lastPage = Math.max(1, Math.ceilDiv(totalCount, pageSize));

        return new PostPageResponseDto(socialPostsDetails, pageNumber > 1, pageNumber < lastPage, lastPage);
    }

    @Override
    public PostResponseDto findById(Long id) {
        SocialPost post = getPostOrThrow(id);
        return SocialPostMapper.toDto(post, commentRepository.countByPostId(id));
    }

    @Override
    public PostResponseDto create(CreatePostRequestDto dto) {
        SocialPost post = SocialPostMapper.toModel(dto);

        normalizeTags(post);

        post = socialPostRepository.create(post);
        return SocialPostMapper.toDto(post, 0);
    }

    @Override
    @Transactional
    public PostResponseDto update(Long id, UpdatePostRequestDto dto) {
        if (!Objects.equals(id, dto.id())) {
            throw new IllegalArgumentException("Не совпадают ID из URL и DTO: id = %s, dto.id = %s".formatted(id, dto.id()));
        }

        SocialPost post = getPostOrThrow(id);
        SocialPostMapper.updateModel(post, dto);

        normalizeTags(post);

        if (!socialPostRepository.update(post)) {
            throw new NoSuchElementException("Не найден пост с id = %s".formatted(id));
        }

        return SocialPostMapper.toDto(post, commentRepository.countByPostId(id));
    }

    @Override
    public void deleteById(Long id) {
        if (!socialPostRepository.deleteById(id)) {
            throw new NoSuchElementException("Не найден пост с id = %s".formatted(id));
        }
    }

    @Override
    public int incrementLikes(Long id) {
        return socialPostRepository.incrementLikes(id).orElseThrow(() -> new NoSuchElementException("Не найден пост с id = %s".formatted(id)));
    }

    @Override
    public void saveImage(Long id, byte[] image) {
        if (!socialPostRepository.saveImage(id, image)) {
            throw new NoSuchElementException("Не найден пост с id = %s".formatted(id));
        }
    }

    @Override
    public byte[] findImageById(Long id) {
        return socialPostRepository.findImageById(id)
                .orElseThrow(() -> new NoSuchElementException("Не найдено изображение поста с id = %s".formatted(id)));
    }

    private SocialPost getPostOrThrow(Long id) {
        return socialPostRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Не найден пост с id = %s".formatted(id)));
    }

    private void normalizeTags(SocialPost post) {
        if (post.getTags() == null) {
            post.setTags(new String[0]);
        }
    }
}
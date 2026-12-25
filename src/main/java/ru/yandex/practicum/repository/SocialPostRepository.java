package ru.yandex.practicum.repository;

import ru.yandex.practicum.model.SocialPost;

import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;

public interface SocialPostRepository {

    List<SocialPost> findAll(String query, String[] tags, int offset, int limit);

    int count(String query, String[] tags);

    Optional<SocialPost> findById(Long id);

    boolean existsById(Long id);

    SocialPost create(SocialPost socialPost);

    boolean update(SocialPost socialPost);

    boolean deleteById(Long id);

    OptionalInt incrementLikes(Long id);

    boolean saveImage(Long id, byte[] image);

    Optional<byte[]> findImageById(Long id);
}

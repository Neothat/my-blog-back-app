package ru.yandex.practicum.repository;

import ru.yandex.practicum.model.SocialPost;

import java.util.List;
import java.util.Optional;

public interface SocialPostRepository {

    List<SocialPost> findAll();

    Optional<SocialPost> findById(Long id);

    SocialPost create(SocialPost socialPost);

    boolean update(SocialPost socialPost);

    boolean deleteById(Long id);

    int incrementLikes(Long id);

    boolean saveImage(Long id, byte[] image);

    Optional<byte[]> findImageById(Long id);
}

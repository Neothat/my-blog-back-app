package ru.yandex.practicum.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class SocialPost {
    private Long id;
    private String title;
    private String text;
    private String[] tags;
    private int likesCount;
    private byte[] image;
}

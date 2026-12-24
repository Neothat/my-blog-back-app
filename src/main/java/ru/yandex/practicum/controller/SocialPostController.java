package ru.yandex.practicum.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import ru.yandex.practicum.dto.request.CreatePostRequestDto;
import ru.yandex.practicum.dto.request.UpdatePostRequestDto;
import ru.yandex.practicum.dto.response.PostPageResponseDto;
import ru.yandex.practicum.dto.response.PostResponseDto;
import ru.yandex.practicum.service.SocialPostService;

import java.io.IOException;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/posts")
public class SocialPostController {

    private final SocialPostService socialPostService;

    @GetMapping
    public PostPageResponseDto findAll(@RequestParam String search,
                                       @RequestParam int pageNumber,
                                       @RequestParam int pageSize) {
        return socialPostService.findAll(search, pageNumber, pageSize);
    }

    @RequestMapping(value = "/{id}", method = {RequestMethod.GET, RequestMethod.POST})
    public PostResponseDto findById(@PathVariable Long id) {
        return socialPostService.findById(id);
    }

    @PostMapping
    public PostResponseDto create(@Valid @RequestBody CreatePostRequestDto dto) {
        return socialPostService.create(dto);
    }

    @PutMapping("/{id}")
    public PostResponseDto update(@PathVariable Long id,
                                  @Valid @RequestBody UpdatePostRequestDto dto) {
        return socialPostService.update(id, dto);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteById(@PathVariable Long id) {
        socialPostService.deleteById(id);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/{id}/likes")
    public int incrementLikes(@PathVariable Long id) {
        return socialPostService.incrementLikes(id);
    }

    @PutMapping(value = "/{id}/image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Void> saveImage(@PathVariable Long id,
                                          @RequestParam MultipartFile image) throws IOException {
        socialPostService.saveImage(id, image.getBytes());
        return ResponseEntity.ok().build();
    }

    @GetMapping(value = "/{id}/image", produces = MediaType.APPLICATION_OCTET_STREAM_VALUE)
    public byte[] findImageById(@PathVariable Long id) {
        return socialPostService.findImageById(id);
    }
}
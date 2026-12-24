package ru.yandex.practicum.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;
import ru.yandex.practicum.dto.request.CreatePostRequestDto;
import ru.yandex.practicum.dto.request.UpdatePostRequestDto;
import ru.yandex.practicum.model.Comment;
import ru.yandex.practicum.model.SocialPost;
import ru.yandex.practicum.repository.CommentRepository;
import ru.yandex.practicum.repository.SocialPostRepository;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class SocialPostControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private SocialPostRepository socialPostRepository;

    @Autowired
    private CommentRepository commentRepository;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void findAll_shouldReturnPostsWithPagination() throws Exception {
        createPost("First", "Text", "java");
        SocialPost post = createPost("Second", "a".repeat(150), "java");
        commentRepository.create(new Comment(null, post.getId(), "Comment"));

        MvcResult result = mockMvc.perform(get("/api/posts")
                .param("search", "")
                .param("pageNumber", "1")
                .param("pageSize", "1")).andReturn();

        assertEquals(200, result.getResponse().getStatus());
        JsonNode response = readJson(result);
        assertTrue(response.get("posts").isArray());
        assertEquals(1, response.get("posts").size());
        JsonNode item = response.get("posts").get(0);
        assertEquals(post.getId().longValue(), item.get("id").asLong());
        assertEquals("a".repeat(128) + "…", item.get("text").asText());
        assertEquals(1, item.get("commentsCount").asInt());
        assertFalse(response.get("hasPrev").asBoolean());
        assertTrue(response.get("hasNext").asBoolean());
        assertEquals(2, response.get("lastPage").asInt());
    }

    @Test
    void findAll_shouldFilterPosts() throws Exception {
        SocialPost post = createPost("Spring Framework", "Text", "java", "web");
        createPost("Spring Data", "Text", "java");
        createPost("Java Core", "Text", "java", "web");

        MvcResult result = mockMvc.perform(get("/api/posts")
                .param("search", "Spring #java #web")
                .param("pageNumber", "1")
                .param("pageSize", "5")).andReturn();

        assertEquals(200, result.getResponse().getStatus());
        JsonNode response = readJson(result);
        assertEquals(1, response.get("posts").size());
        assertEquals(post.getId().longValue(), response.get("posts").get(0).get("id").asLong());
        assertEquals(1, response.get("lastPage").asInt());
    }

    @Test
    void findAll_whenPageSizeMissing_shouldReturnBadRequest() throws Exception {
        MvcResult result = mockMvc.perform(get("/api/posts")
                .param("search", "")
                .param("pageNumber", "1")).andReturn();

        assertEquals(400, result.getResponse().getStatus());
    }

    @ParameterizedTest
    @CsvSource({"0, 5", "2147483647, 2", "1073741825, 4"})
    void findAll_whenPaginationInvalid_shouldReturnBadRequest(String pageNumber, String pageSize) throws Exception {
        MvcResult result = mockMvc.perform(get("/api/posts")
                .param("search", "")
                .param("pageNumber", pageNumber)
                .param("pageSize", pageSize)).andReturn();

        assertEquals(400, result.getResponse().getStatus());
    }

    @Test
    void findById_shouldReturnFullPost() throws Exception {
        SocialPost post = createPost("Post", "a".repeat(150), "java");
        socialPostRepository.incrementLikes(post.getId());
        commentRepository.create(new Comment(null, post.getId(), "Comment"));

        MvcResult result = mockMvc.perform(get("/api/posts/{id}", post.getId())).andReturn();

        assertEquals(200, result.getResponse().getStatus());
        JsonNode response = readJson(result);
        assertPost(response, post.getId(), post.getTitle(), post.getText(), post.getTags());
        assertEquals(1, response.get("likesCount").asInt());
        assertEquals(1, response.get("commentsCount").asInt());
    }

    @Test
    void findById_usingPost_shouldReturnPost() throws Exception {
        SocialPost post = createPost("Post", "Text", "java");

        MvcResult result = mockMvc.perform(post("/api/posts/{id}", post.getId())).andReturn();

        assertEquals(200, result.getResponse().getStatus());
        assertPost(readJson(result), post.getId(), post.getTitle(), post.getText(), post.getTags());
    }

    @Test
    void findById_whenPostNotFound_shouldReturnNotFound() throws Exception {
        MvcResult result = mockMvc.perform(get("/api/posts/{id}", -1L)).andReturn();

        assertEquals(404, result.getResponse().getStatus());
    }

    @Test
    void create_shouldCreatePost() throws Exception {
        CreatePostRequestDto dto = new CreatePostRequestDto("New post", "Текст поста", new String[]{"java", "spring"});

        MvcResult result = mockMvc.perform(post("/api/posts")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsBytes(dto))).andReturn();

        assertEquals(200, result.getResponse().getStatus());
        JsonNode response = readJson(result);
        assertTrue(response.get("id").isIntegralNumber());
        long id = response.get("id").asLong();
        assertPost(response, id, dto.title(), dto.text(), dto.tags());
        assertEquals(0, response.get("likesCount").asInt());
        assertEquals(0, response.get("commentsCount").asInt());
        assertEquals(dto.text(), socialPostRepository.findById(id).orElseThrow().getText());
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{\"text\":\"Text\"}",
            "{\"title\":\"Post\"}",
            "{\"title\":\"   \",\"text\":\"Text\"}"
    })
    void create_whenRequiredFieldMissingOrBlank_shouldReturnBadRequest(String body) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/posts")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body)).andReturn();

        assertEquals(400, result.getResponse().getStatus());
        assertEquals(0, socialPostRepository.count("", new String[0]));
    }

    @Test
    void update_whenTitleTooLong_shouldReturnBadRequest() throws Exception {
        SocialPost post = createPost("Post", "Text");
        UpdatePostRequestDto dto = new UpdatePostRequestDto(post.getId(), "a".repeat(256), "New text", null);

        MvcResult result = mockMvc.perform(put("/api/posts/{id}", post.getId())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsBytes(dto))).andReturn();

        assertEquals(400, result.getResponse().getStatus());
        assertEquals("Post", socialPostRepository.findById(post.getId()).orElseThrow().getTitle());
    }

    @Test
    void update_shouldUpdatePost() throws Exception {
        SocialPost post = createPost("Old title", "Old text", "java");
        UpdatePostRequestDto dto = new UpdatePostRequestDto(post.getId(), "New title", "New text", new String[]{"spring"});

        MvcResult result = mockMvc.perform(put("/api/posts/{id}", post.getId())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsBytes(dto))).andReturn();

        assertEquals(200, result.getResponse().getStatus());
        assertPost(readJson(result), post.getId(), dto.title(), dto.text(), dto.tags());
        assertEquals(dto.title(), socialPostRepository.findById(post.getId()).orElseThrow().getTitle());
    }

    @Test
    void update_whenIdsMismatch_shouldReturnBadRequest() throws Exception {
        SocialPost post = createPost("Post", "Text");
        UpdatePostRequestDto dto = new UpdatePostRequestDto(-1L, "Changed", "Text", new String[0]);

        MvcResult result = mockMvc.perform(put("/api/posts/{id}", post.getId())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsBytes(dto))).andReturn();

        assertEquals(400, result.getResponse().getStatus());
        assertEquals("Post", socialPostRepository.findById(post.getId()).orElseThrow().getTitle());
    }

    @Test
    void deleteById_shouldDeletePostWithComments() throws Exception {
        SocialPost post = createPost("Post", "Text");
        commentRepository.create(new Comment(null, post.getId(), "Comment"));

        MvcResult result = mockMvc.perform(delete("/api/posts/{id}", post.getId())).andReturn();

        assertEquals(200, result.getResponse().getStatus());
        assertEquals(0, result.getResponse().getContentAsByteArray().length);
        assertTrue(socialPostRepository.findById(post.getId()).isEmpty());
        assertEquals(0, commentRepository.countByPostId(post.getId()));
    }

    @Test
    void incrementLikes_shouldReturnNewCount() throws Exception {
        SocialPost post = createPost("Post", "Text");

        MvcResult result = mockMvc.perform(post("/api/posts/{id}/likes", post.getId())).andReturn();

        assertEquals(200, result.getResponse().getStatus());
        JsonNode response = readJson(result);
        assertTrue(response.isIntegralNumber());
        assertEquals(1, response.asInt());
        assertEquals(1, socialPostRepository.findById(post.getId()).orElseThrow().getLikesCount());
    }

    @Test
    void incrementLikes_whenPostNotFound_shouldReturnNotFound() throws Exception {
        MvcResult result = mockMvc.perform(post("/api/posts/{id}/likes", -1L)).andReturn();

        assertEquals(404, result.getResponse().getStatus());
    }

    @Test
    void saveImage_shouldSaveImage() throws Exception {
        SocialPost post = createPost("Post", "Text");
        byte[] image = {1, 2, 3};
        MockMultipartFile file = new MockMultipartFile("image", "image.png", MediaType.IMAGE_PNG_VALUE, image);

        MvcResult result = mockMvc.perform(multipart(HttpMethod.PUT, "/api/posts/{id}/image", post.getId()).file(file)).andReturn();

        assertEquals(200, result.getResponse().getStatus());
        assertEquals(0, result.getResponse().getContentAsByteArray().length);
        assertArrayEquals(image, socialPostRepository.findImageById(post.getId()).orElseThrow());
    }

    @Test
    void findImageById_shouldReturnImage() throws Exception {
        SocialPost post = createPost("Post", "Text");
        byte[] image = {1, 2, 3};
        socialPostRepository.saveImage(post.getId(), image);

        MvcResult result = mockMvc.perform(get("/api/posts/{id}/image", post.getId())).andReturn();

        assertEquals(200, result.getResponse().getStatus());
        assertEquals(MediaType.APPLICATION_OCTET_STREAM_VALUE, result.getResponse().getContentType());
        assertArrayEquals(image, result.getResponse().getContentAsByteArray());
    }

    @Test
    void findImageById_whenNoImage_shouldReturnNotFound() throws Exception {
        SocialPost post = createPost("Post", "Text");

        MvcResult result = mockMvc.perform(get("/api/posts/{id}/image", post.getId())).andReturn();

        assertEquals(404, result.getResponse().getStatus());
    }

    private SocialPost createPost(String title, String text, String... tags) {
        return socialPostRepository.create(new SocialPost(null, title, text, tags, 0));
    }

    private JsonNode readJson(MvcResult result) throws Exception {
        assertNotNull(result.getResponse().getContentType());
        assertTrue(MediaType.APPLICATION_JSON.isCompatibleWith(MediaType.parseMediaType(result.getResponse().getContentType())));
        return objectMapper.readTree(result.getResponse().getContentAsByteArray());
    }

    private void assertPost(JsonNode post, long id, String title, String text, String[] tags) {
        assertEquals(id, post.get("id").asLong());
        assertEquals(title, post.get("title").asText());
        assertEquals(text, post.get("text").asText());
        assertTrue(post.get("tags").isArray());
        assertEquals(tags.length, post.get("tags").size());
        for (int i = 0; i < tags.length; i++) {
            assertEquals(tags[i], post.get("tags").get(i).asText());
        }
    }
}
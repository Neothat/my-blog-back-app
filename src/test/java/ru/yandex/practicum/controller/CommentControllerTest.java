package ru.yandex.practicum.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.junit.jupiter.web.SpringJUnitWebConfig;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;
import ru.yandex.practicum.config.AppConfig;
import ru.yandex.practicum.config.WebConfig;
import ru.yandex.practicum.dto.request.CreateCommentRequestDto;
import ru.yandex.practicum.dto.request.UpdateCommentRequestDto;
import ru.yandex.practicum.model.Comment;
import ru.yandex.practicum.model.SocialPost;
import ru.yandex.practicum.repository.CommentRepository;
import ru.yandex.practicum.repository.SocialPostRepository;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;

@SpringJUnitWebConfig({AppConfig.class, WebConfig.class})
@TestPropertySource(locations = "classpath:application-test.properties")
@Transactional
class CommentControllerTest {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private CommentRepository commentRepository;

    @Autowired
    private SocialPostRepository socialPostRepository;

    private final ObjectMapper objectMapper = new ObjectMapper();
    private MockMvc mockMvc;
    private Long postId;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).build();
        postId = socialPostRepository.create(new SocialPost(null, "Post", "Text", new String[]{"java"}, 0, null)).getId();
    }

    @Test
    void findAllByPostId_shouldReturnComments() throws Exception {
        createComment("1 comment");
        createComment("2 comment");

        MvcResult result = mockMvc.perform(get("/api/posts/{postId}/comments", postId)).andReturn();

        assertEquals(200, result.getResponse().getStatus());
        JsonNode comments = readJson(result);
        assertTrue(comments.isArray());
        assertEquals(2, comments.size());
        for (JsonNode comment : comments) {
            assertEquals(postId.longValue(), comment.get("postId").asLong());
        }
        assertTrue(comments.toString().contains("1 comment"));
        assertTrue(comments.toString().contains("2 comment"));
    }

    @Test
    void findAllByPostId_whenNoComments_shouldReturnEmptyArray() throws Exception {
        MvcResult result = mockMvc.perform(get("/api/posts/{postId}/comments", postId)).andReturn();

        assertEquals(200, result.getResponse().getStatus());
        JsonNode comments = readJson(result);
        assertTrue(comments.isArray());
        assertEquals(0, comments.size());
    }

    @Test
    void findByPostIdAndId_shouldReturnComment() throws Exception {
        Comment comment = createComment("Comment");

        MvcResult result = mockMvc.perform(get("/api/posts/{postId}/comments/{id}", postId, comment.getId())).andReturn();

        assertEquals(200, result.getResponse().getStatus());
        assertComment(readJson(result), comment.getId(), "Comment");
    }

    @Test
    void create_shouldCreateComment() throws Exception {
        CreateCommentRequestDto dto = new CreateCommentRequestDto("New comment", postId);

        MvcResult result = mockMvc.perform(post("/api/posts/{postId}/comments", postId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsBytes(dto))).andReturn();

        assertEquals(200, result.getResponse().getStatus());
        JsonNode response = readJson(result);
        assertTrue(response.get("id").isIntegralNumber());
        long id = response.get("id").asLong();
        assertComment(response, id, dto.text());
        assertEquals(dto.text(), commentRepository.findByPostIdAndId(postId, id).orElseThrow().getText());
    }

    @Test
    void update_shouldUpdateComment() throws Exception {
        Comment comment = createComment("Old text");
        UpdateCommentRequestDto dto = new UpdateCommentRequestDto(comment.getId(), "New text", postId);

        MvcResult result = mockMvc.perform(put("/api/posts/{postId}/comments/{id}", postId, comment.getId())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsBytes(dto))).andReturn();

        assertEquals(200, result.getResponse().getStatus());
        assertComment(readJson(result), comment.getId(), dto.text());
        assertEquals(dto.text(), commentRepository.findByPostIdAndId(postId, comment.getId()).orElseThrow().getText());
    }

    @Test
    void deleteByPostIdAndId_shouldDeleteComment() throws Exception {
        Comment comment = createComment("Comment");

        MvcResult result = mockMvc.perform(delete("/api/posts/{postId}/comments/{id}", postId, comment.getId())).andReturn();

        assertEquals(200, result.getResponse().getStatus());
        assertEquals(0, result.getResponse().getContentAsByteArray().length);
        assertTrue(commentRepository.findByPostIdAndId(postId, comment.getId()).isEmpty());
    }

    @Test
    void findByPostIdAndId_whenCommentNotFound_shouldReturnNotFound() throws Exception {
        MvcResult result = mockMvc.perform(get("/api/posts/{postId}/comments/{id}", postId, -1L)).andReturn();

        assertEquals(404, result.getResponse().getStatus());
    }

    @Test
    void create_whenPostIdsMismatch_shouldReturnBadRequest() throws Exception {
        CreateCommentRequestDto dto = new CreateCommentRequestDto("Comment", -1L);

        MvcResult result = mockMvc.perform(post("/api/posts/{postId}/comments", postId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsBytes(dto))).andReturn();

        assertEquals(400, result.getResponse().getStatus());
        assertEquals(0, commentRepository.countByPostId(postId));
    }

    @Test
    void findAllByPostId_whenPostIdInvalid_shouldReturnBadRequest() throws Exception {
        MvcResult result = mockMvc.perform(get("/api/posts/{postId}/comments", "undefined")).andReturn();

        assertEquals(400, result.getResponse().getStatus());
    }

    private Comment createComment(String text) {
        return commentRepository.create(new Comment(null, postId, text));
    }

    private JsonNode readJson(MvcResult result) throws Exception {
        assertNotNull(result.getResponse().getContentType());
        assertTrue(MediaType.APPLICATION_JSON.isCompatibleWith(MediaType.parseMediaType(result.getResponse().getContentType())));
        return objectMapper.readTree(result.getResponse().getContentAsByteArray());
    }

    private void assertComment(JsonNode comment, long id, String text) {
        assertEquals(id, comment.get("id").asLong());
        assertEquals(postId.longValue(), comment.get("postId").asLong());
        assertEquals(text, comment.get("text").asText());
    }
}
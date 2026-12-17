package br.com.identidadevisual.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.forwardedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
class VisualIdentityControllerTest {

    @Autowired
    private WebApplicationContext webApplicationContext;

    private MockMvc mockMvc;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).build();
    }

    @Test
    void shouldListAllSkillsAndExposeOpenApiDocs() throws Exception {
        mockMvc.perform(get("/api/v1/skills"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));

        mockMvc.perform(get("/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.openapi").exists());
    }

    @Test
    void shouldCreateSessionUploadReferenceAndListReferences() throws Exception {
        MvcResult sessionResult = mockMvc.perform(post("/api/v1/sessions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\":\"tester-1\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.sessionId").isNotEmpty())
                .andExpect(jsonPath("$.userId").value("tester-1"))
                .andReturn();

        JsonNode json = objectMapper.readTree(sessionResult.getResponse().getContentAsString());
        String sessionId = json.get("sessionId").asText();

        MockMultipartFile refFile = new MockMultipartFile(
                "files",
                "paleta-referencia.json",
                "application/json",
                "{\"primary\":\"#1B2A4A\"}".getBytes(StandardCharsets.UTF_8)
        );
        mockMvc.perform(multipart("/api/v1/sessions/{sessionId}/references", sessionId)
                        .file(refFile)
                        .param("descriptions", "Tokens de cor atuais")
                        .param("userId", "tester-1"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$[0].originalFilename").value("paleta-referencia.json"))
                .andExpect(jsonPath("$[0].description").value("Tokens de cor atuais"));

        mockMvc.perform(get("/api/v1/sessions/{sessionId}/references", sessionId)
                        .param("userId", "tester-1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].mimeType").value("application/json"));
    }

    @Test
    void shouldReturnProblemDetailForMissingSessionAndInvalidReferenceFile() throws Exception {
        mockMvc.perform(get("/api/v1/sessions/inexistente"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.title").value("Sessao nao encontrada"));

        MvcResult sessionResult = mockMvc.perform(post("/api/v1/sessions"))
                .andExpect(status().isCreated())
                .andReturn();
        String sessionId = objectMapper.readTree(sessionResult.getResponse().getContentAsString())
                .get("sessionId").asText();

        MockMultipartFile invalidFile = new MockMultipartFile(
                "files",
                "arquivo.bin",
                "application/octet-stream",
                new byte[]{1, 2, 3}
        );

        MvcResult errorResult = mockMvc.perform(multipart("/api/v1/sessions/{sessionId}/references", sessionId)
                        .file(invalidFile))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andReturn();

        assertThat(errorResult.getResponse().getContentAsString()).contains("invalid-reference-file");
    }

    @Test
    void shouldServeAdkWebDevUiAndSessionApi() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/dev-ui/"));

        mockMvc.perform(get("/dev-ui"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/dev-ui/"));

        mockMvc.perform(get("/dev-ui/"))
                .andExpect(status().isOk())
                .andExpect(forwardedUrl("/dev-ui/index.html"));

        mockMvc.perform(get("/dev-ui/index.html"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("<app-root")));

        mockMvc.perform(get("/dev-ui/assets/config/runtime-config.json"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.backendUrl").exists());

        mockMvc.perform(get("/list-apps"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0]").value("identidade_visual_agent"));

        MvcResult adkSessionResult = mockMvc.perform(
                        post("/apps/identidade_visual_agent/users/dev-user/sessions"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").isNotEmpty())
                .andExpect(jsonPath("$.appName").value("identidade_visual_agent"))
                .andExpect(jsonPath("$.userId").value("dev-user"))
                .andReturn();

        String adkSessionId = objectMapper.readTree(adkSessionResult.getResponse().getContentAsString())
                .get("id").asText();

        mockMvc.perform(get("/apps/identidade_visual_agent/users/dev-user/sessions/{sessionId}", adkSessionId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(adkSessionId));
    }
}

package br.com.identidadevisual.controller;

import br.com.identidadevisual.service.ManualArtifactRegistry;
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

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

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

    @Autowired
    private ManualArtifactRegistry manualArtifactRegistry;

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

    @Test
    void shouldPackageAllSessionArtifactsIntoBrandKitZipBundle() throws Exception {
        MvcResult sessionResult = mockMvc.perform(post("/api/v1/sessions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\":\"bundle-user\"}"))
                .andExpect(status().isCreated())
                .andReturn();

        String sessionId = objectMapper.readTree(sessionResult.getResponse().getContentAsString())
                .get("sessionId").asText();

        mockMvc.perform(get("/api/v1/sessions/{sessionId}/manuals/bundle.zip", sessionId)
                        .param("userId", "bundle-user"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));

        manualArtifactRegistry.saveAndRegister(
                "bundle-user", sessionId,
                "manual-identidade-visual-brasa-grao-v1-0.pdf",
                "Brasa & Grao", "1.0", "%PDF-1.4 mock".getBytes(StandardCharsets.UTF_8)
        );
        manualArtifactRegistry.saveAndRegister(
                "bundle-user", sessionId,
                "design-tokens-brasa-grao.tokens.json",
                "Brasa & Grao", "1.0", "{\"color\":{}}".getBytes(StandardCharsets.UTF_8)
        );
        manualArtifactRegistry.saveAndRegister(
                "bundle-user", sessionId,
                "logo-monograma-dark-brasa-grao.svg",
                "Brasa & Grao", "1.0", "<svg/>".getBytes(StandardCharsets.UTF_8)
        );
        manualArtifactRegistry.saveAndRegister(
                "bundle-user", sessionId,
                "logo-simbolo-dark-brasa-grao.png",
                "Brasa & Grao", "1.0", new byte[]{1, 2, 3, 4}
        );
        manualArtifactRegistry.saveAndRegister(
                "bundle-user", sessionId,
                "icone-01-seguranca-brasa-grao.png",
                "Brasa & Grao", "1.0", new byte[]{1, 2, 3, 4}
        );
        manualArtifactRegistry.saveAndRegister(
                "bundle-user", sessionId,
                "banner-og-brasa-grao.png",
                "Brasa & Grao", "1.0", new byte[]{1, 2, 3, 4}
        );
        manualArtifactRegistry.saveAndRegister(
                "bundle-user", sessionId,
                "direcao-visual-brasa-grao.png",
                "Brasa & Grao", "1.0", new byte[]{1, 2, 3, 4}
        );

        MvcResult zipResult = mockMvc.perform(get("/api/v1/sessions/{sessionId}/manuals/bundle.zip", sessionId)
                        .param("userId", "bundle-user"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.parseMediaType("application/zip")))
                .andReturn();

        assertThat(zipResult.getResponse().getHeader("Content-Disposition"))
                .contains("brand-kit-brasa-grao.zip");

        List<String> zipEntries = new ArrayList<>();
        try (ZipInputStream zis = new ZipInputStream(new ByteArrayInputStream(zipResult.getResponse().getContentAsByteArray()))) {
            ZipEntry entry;
            while ((entry = zis.getNextEntry()) != null) {
                zipEntries.add(entry.getName());
            }
        }
        assertThat(zipEntries).containsExactlyInAnyOrder(
                "manual-identidade-visual-brasa-grao-v1-0.pdf",
                "tokens/design-tokens-brasa-grao.tokens.json",
                "logos/logo-monograma-dark-brasa-grao.svg",
                "logos/logo-simbolo-dark-brasa-grao.png",
                "icons/icone-01-seguranca-brasa-grao.png",
                "banners/banner-og-brasa-grao.png",
                "visuals/direcao-visual-brasa-grao.png",
                "README-BRAND-KIT.txt"
        );

        mockMvc.perform(get("/api/v1/sessions/{sessionId}/manuals/banner-og-brasa-grao.png", sessionId)
                        .param("userId", "bundle-user"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.IMAGE_PNG));

        // Sessao REST de usuario customizado nao deve vazar quando userId e omitido
        mockMvc.perform(get("/api/v1/sessions/{sessionId}/manuals/bundle.zip", sessionId))
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldDownloadArtifactsCreatedUnderAdkDevUiSessionWithOrWithoutUserIdParam() throws Exception {
        MvcResult adkSessionResult = mockMvc.perform(
                        post("/apps/identidade_visual_agent/users/user/sessions"))
                .andExpect(status().isOk())
                .andReturn();

        String devUiSessionId = objectMapper.readTree(adkSessionResult.getResponse().getContentAsString())
                .get("id").asText();

        var savedMeta = manualArtifactRegistry.saveAndRegister(
                "user", devUiSessionId,
                "manual-devui.pdf",
                "Marca DevUI", "1.0", "%PDF-1.4 devui".getBytes(StandardCharsets.UTF_8)
        );
        assertThat(savedMeta.downloadUrl())
                .isEqualTo("/api/v1/sessions/" + devUiSessionId + "/manuals/manual-devui.pdf?userId=user");

        // Download usando o downloadUrl completo (?userId=user)
        mockMvc.perform(get(savedMeta.downloadUrl()))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PDF));

        // Download sem query param ?userId= para sessao da Dev UI ("user")
        mockMvc.perform(get("/api/v1/sessions/{sessionId}/manuals/manual-devui.pdf", devUiSessionId))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PDF));

        mockMvc.perform(get("/api/v1/sessions/{sessionId}/manuals/bundle.zip", devUiSessionId))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.parseMediaType("application/zip")));

        // Outro userId explicito continua bloqueado (IDOR protegido)
        mockMvc.perform(get("/api/v1/sessions/{sessionId}/manuals/manual-devui.pdf", devUiSessionId)
                        .param("userId", "attacker"))
                .andExpect(status().isNotFound());
    }
}

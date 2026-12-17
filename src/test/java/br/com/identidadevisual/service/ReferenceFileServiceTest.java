package br.com.identidadevisual.service;

import br.com.identidadevisual.config.AgentProperties;
import br.com.identidadevisual.exception.InvalidReferenceFileException;
import br.com.identidadevisual.service.ReferenceFileService.StoredReferenceFile;
import com.google.adk.artifacts.InMemoryArtifactService;
import com.google.genai.types.Part;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ReferenceFileServiceTest {

    private ReferenceFileService service;

    @BeforeEach
    void setUp() {
        AgentProperties props = new AgentProperties("identidade-visual", "gemini-3.8-flash", "skills", "target/test-manuals", 1024 * 1024);
        service = new ReferenceFileService(props, new InMemoryArtifactService(), new ReferenceFileRegistry());
    }

    @Test
    void shouldStoreBinaryImageAndTextualSvgAndConsumePendingOnce() {
        MockMultipartFile png = new MockMultipartFile(
                "files",
                "../../moodboard/logo-ref.png",
                "image/png",
                new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A}
        );
        MockMultipartFile svg = new MockMultipartFile(
                "files",
                "marca.svg",
                "image/svg+xml",
                "<svg xmlns='http://www.w3.org/2000/svg'><circle cx='10' cy='10' r='8'/></svg>".getBytes(StandardCharsets.UTF_8)
        );
        MockMultipartFile md = new MockMultipartFile(
                "files",
                "briefing.md",
                "application/octet-stream",
                "# Briefing\nMarca minimalista".getBytes(StandardCharsets.UTF_8)
        );

        List<StoredReferenceFile> stored = service.storeReferenceFiles(
                "sess-1",
                "user-1",
                List.of(png, svg, md),
                List.of("Paleta atual", "Logo antigo em vetor", "Briefing inicial"),
                false
        );

        assertThat(stored).hasSize(3);
        assertThat(stored.get(0).metadata().originalFilename()).isEqualTo("logo-ref.png");
        assertThat(stored.get(0).modelPart().inlineData()).isPresent();

        assertThat(stored.get(1).metadata().mimeType()).isEqualTo("image/svg+xml");
        assertThat(stored.get(1).modelPart().inlineData()).isEmpty();
        assertThat(stored.get(1).modelPart().text()).isPresent();

        assertThat(stored.get(2).metadata().mimeType()).isEqualTo("text/markdown");

        List<Part> firstConsume = service.consumePendingReferenceParts("sess-1", "user-1");
        assertThat(firstConsume).hasSize(6);

        List<Part> secondConsume = service.consumePendingReferenceParts("sess-1", "user-1");
        assertThat(secondConsume).isEmpty();
    }

    @Test
    void shouldRejectUnsupportedMimeType() {
        MockMultipartFile exe = new MockMultipartFile(
                "files",
                "malware.exe",
                "application/x-msdownload",
                new byte[]{1, 2, 3}
        );

        assertThatThrownBy(() -> service.storeReferenceFiles("sess-1", "user-1", List.of(exe), List.of(), false))
                .isInstanceOf(InvalidReferenceFileException.class)
                .hasMessageContaining("nao suportado");
    }
}

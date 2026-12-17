package br.com.identidadevisual.service;

import br.com.identidadevisual.config.AgentProperties;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ManualArtifactRegistryTest {

    @TempDir
    Path tempDir;

    @Test
    void shouldIsolateArtifactsByUserIdAndRejectPathTraversal() {
        AgentProperties props = new AgentProperties(
                "identidade-visual", "gemini-3.8-flash", "skills", tempDir.toString(), 1024 * 1024, 120L
        );
        ManualArtifactRegistry registry = new ManualArtifactRegistry(props);

        byte[] content = "%PDF-1.4 sample".getBytes(StandardCharsets.US_ASCII);
        registry.saveAndRegister("user-1", "sess-shared", "manual.pdf", "Marca", "1.0", content);

        assertThat(registry.find("user-1", "sess-shared", "manual.pdf")).isPresent();
        assertThat(registry.listBySession("user-1", "sess-shared")).hasSize(1);

        // Outro usuario nao pode acessar artefato mesmo conhecendo o sessionId
        assertThat(registry.find("user-2", "sess-shared", "manual.pdf")).isEmpty();
        assertThat(registry.listBySession("user-2", "sess-shared")).isEmpty();

        assertThatThrownBy(() ->
                registry.saveAndRegister("user-1", "sess-shared", "../secret.pdf", "Marca", "1.0", content))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("invalido");
    }
}

package br.com.identidadevisual.pdf;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class BrandArtifactsW3cTokensTest {

    private final BrandArtifactsGenerator generator = new BrandArtifactsGenerator();
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void shouldGenerateValidW3cDesignTokensJson() throws Exception {
        BrandManualSpec spec = objectMapper.readValue("""
                {
                  "nomeMarca": "Brasa & Grão",
                  "versao": "2.0",
                  "modoPadrao": "light",
                  "estiloDisplay": "serif",
                  "raioBordaPx": 8,
                  "bigIdea": "Calor Artesanal",
                  "primaria": "#14342B",
                  "secundaria": "#465550",
                  "destaqueLight": "#9E532C",
                  "destaqueDark": "#D68E64",
                  "fonteDisplay": "Playfair Display",
                  "fonteCorpo": "Inter"
                }
                """, BrandManualSpec.class);

        String json = generator.generateW3cDesignTokensJson(spec);
        JsonNode root = objectMapper.readTree(json);

        assertThat(root.path("$description").asText()).contains("Brasa & Grão");
        assertThat(root.path("color").path("brand").path("primary").path("$type").asText()).isEqualTo("color");
        assertThat(root.path("color").path("brand").path("primary").path("$value").asText()).isEqualTo("#14342B");
        assertThat(root.path("color").path("scale").path("primary").path("500").path("$value").asText()).matches("^#[0-9A-F]{6}$");
        assertThat(root.path("color").path("scale").path("primary").size()).isEqualTo(11);
        assertThat(root.path("typography").path("fontFamily").path("display").path("$type").asText()).isEqualTo("fontFamily");
        assertThat(root.path("typography").path("fontFamily").path("display").path("$value").get(0).asText()).isEqualTo("Playfair Display");
        assertThat(root.path("dimension").path("radius").path("md").path("$type").asText()).isEqualTo("dimension");
        assertThat(root.path("dimension").path("radius").path("md").path("$value").asText()).isEqualTo("8px");
    }
}

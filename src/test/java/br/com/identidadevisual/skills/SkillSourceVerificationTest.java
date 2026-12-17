package br.com.identidadevisual.skills;

import com.google.adk.skills.Frontmatter;
import com.google.adk.skills.LocalSkillSource;
import com.google.common.collect.ImmutableMap;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class SkillSourceVerificationTest {

    @Test
    void shouldLoadAllCopiedSkillsFromProjectSkillsDirectory() {
        LocalSkillSource source = new LocalSkillSource(Path.of("skills").toAbsolutePath().normalize());

        ImmutableMap<String, Frontmatter> frontmatters = source.listFrontmatters().blockingGet();

        assertThat(frontmatters.keySet()).containsExactlyInAnyOrderElementsOf(Set.of(
                "identidade-visual",
                "frontend-design"
        ));

        String mainInstructions = source.loadInstructions("identidade-visual").blockingGet();
        assertThat(mainInstructions)
                .contains("Fase 1: Entrevista de Briefing")
                .contains("Fase 2: Apresentação de Alinhamento")
                .contains("Fase 3: Geração do PDF Detalhado");
    }
}

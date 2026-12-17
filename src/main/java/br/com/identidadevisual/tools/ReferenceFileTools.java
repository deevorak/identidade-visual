package br.com.identidadevisual.tools;

import br.com.identidadevisual.service.ReferenceFileRegistry;
import br.com.identidadevisual.service.ReferenceFileRegistry.ReferenceFileMetadata;
import com.google.adk.tools.Annotations.Schema;
import com.google.adk.tools.ToolContext;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Ferramenta do Google ADK para listar os arquivos de referencia anexados a sessao atual.
 */
@Component
public class ReferenceFileTools {

    private final ReferenceFileRegistry referenceFileRegistry;

    public ReferenceFileTools(ReferenceFileRegistry referenceFileRegistry) {
        this.referenceFileRegistry = referenceFileRegistry;
    }

    @Schema(
            name = "listarArquivosReferencia",
            description = "Lista todos os arquivos de referencia (imagens, PDFs, SVGs, briefings, tokens) enviados para a sessao atual."
    )
    public Map<String, Object> listarArquivosReferencia(ToolContext toolContext) {
        String sessionId = toolContext.sessionId();
        String userId = toolContext.userId();
        List<ReferenceFileMetadata> registered = referenceFileRegistry.listBySession(userId, sessionId);
        List<String> artifactKeys = toolContext.listArtifacts().blockingGet();

        List<Map<String, Object>> files = registered.stream()
                .map(meta -> {
                    Map<String, Object> item = new LinkedHashMap<>();
                    item.put("artifactName", meta.artifactName());
                    item.put("originalFilename", meta.originalFilename());
                    item.put("mimeType", meta.mimeType());
                    item.put("sizeBytes", meta.sizeBytes());
                    item.put("description", meta.description() != null ? meta.description() : "");
                    return item;
                })
                .toList();

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("status", "success");
        result.put("sessionId", sessionId);
        result.put("totalReferencia", files.size());
        result.put("arquivosReferencia", files);
        result.put("todosArtefatosSessao", artifactKeys != null ? artifactKeys : List.of());
        result.put("instrucao", "Para inspecionar visualmente imagens ou PDFs de referencia salvos como artefatos, utilize a ferramenta load_artifacts informando o artifactName.");
        return result;
    }
}

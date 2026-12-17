package br.com.identidadevisual.exception;

/**
 * Lancada quando um artefato ou manual PDF nao e encontrado na sessao.
 */
public class ArtifactNotFoundException extends RuntimeException {
    public ArtifactNotFoundException(String artifactName, String sessionId) {
        super("Artefato '%s' nao encontrado na sessao '%s'.".formatted(artifactName, sessionId));
    }
}

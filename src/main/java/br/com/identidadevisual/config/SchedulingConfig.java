package br.com.identidadevisual.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Habilita o agendamento de tarefas periodicas (expiracao de sessoes e limpeza de buckets).
 */
@Configuration
@EnableScheduling
@ConditionalOnProperty(name = "app.session.cleanup-enabled", havingValue = "true", matchIfMissing = true)
public class SchedulingConfig {
}

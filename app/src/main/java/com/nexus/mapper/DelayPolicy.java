package com.nexus.mapper;

/**
 * Regras puras (sem Android) dos atrasos por tecla. Precisao real: 1 ms,
 * porque o Handler do Android trabalha em milissegundos inteiros.
 * 0 ms = nenhum atraso artificial adicionado pelo NEXUS.
 */
public final class DelayPolicy {
    public static final int DEFAULT_REPEAT_MS = 90;
    public static final int MAX_MS_DEFAULT = 1000;
    public static final int MAX_MS_LIMIT = 5000;

    private DelayPolicy() { }

    /** Limita o valor entre 0 e o maximo configurado. */
    public static int clamp(int ms, int max) {
        int m = Math.max(0, Math.min(max, MAX_MS_LIMIT));
        return Math.max(0, Math.min(ms, m));
    }

    /** Atraso antes de a acao acontecer (0 se desligado). */
    public static int activationMs(boolean on, int ms) { return on ? Math.max(0, ms) : 0; }

    /** Duracao fixa do toque (0 = segue o tempo em que a tecla fica apertada). */
    public static int holdMs(boolean on, int ms) { return on ? Math.max(0, ms) : 0; }

    /** Intervalo da repeticao (turbo). */
    public static int repeatMs(boolean on, int ms) { return on && ms > 0 ? ms : DEFAULT_REPEAT_MS; }

    /** true quando a ativacao deve ser ignorada por estar dentro da janela de debounce. */
    public static boolean blocked(long lastActivation, long now, int debounceMs) {
        return debounceMs > 0 && lastActivation > 0 && now - lastActivation < debounceMs;
    }
}

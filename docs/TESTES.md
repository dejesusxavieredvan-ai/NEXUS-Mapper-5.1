# Testes
**Automáticos**
* `app/src/test` (JUnit, rodam no Actions): `DelayPolicyTest` (5 casos: 0 ms, limite, repetição, hold, debounce) e `VistaMathTest` (6 casos: neutro, X/Y independentes, inverter Y, aceleração, suavização, limites).
* `tests/web/ui_test.py` (Playwright + ponte Android simulada): 50 verificações — 6 seções, tela limpa, adicionar, **X exclui só um controle**, desfazer, **Salvar persiste e reabre igual**, aviso de não salvo, delay independente por tecla, slider = campo numérico, decimal/limite rejeitados com explicação, **Vista X/Y salvos no perfil**, ausência de sensibilidade de câmera fora da Vista, perfis (criar, duplicar, exportar, importar, importar inválido, excluir), métricas reais, 6 estados do Shizuku.

**Manuais no aparelho (checklist)**
1. Instalar APK; ícone NEXUS aparece. 2. Início mostra o estado real do Shizuku. 3. Autorizar → "Autorizado". 4. Permitir sobreposição. 5. Editor: adicionar W, mover, redimensionar, ⚙ delay, ✕ excluir, Salvar, fechar e reabrir o app. 6. Jogar: bolinha N aparece; tecla vira toque; Vista move a câmera com mouse físico. 7. Dispositivo → Capacidades. 8. HUD liga/desliga pela notificação.

**v5.1 (auditoria)** — `AimControllerTest` (6 casos: conservação do movimento em reposicionamentos, delta gigante, parar, 5.000 ciclos captura/solta, suavização). Rodado aqui com JDK 21 e um JUnit simulado (17/17 com DelayPolicy e VistaMath); no Actions roda com o JUnit real. Suíte web: 59 verificações, 0 falhas. Registros em `docs/evidencias/`.

# NEXUS Mapper 5.2 — Bugs e auditoria

Data: 2026-12-13. Base: ZIP `NEXUS-MAPPER-HANDOFF-CLAUDE-COMPLETO.zip` / projeto `NEXUS-Mapper-nexus-v3`.

## Inventário
- Aplicativo Android Java com interface WebView em `app/src/main/assets/index.html`.
- Serviços: `OverlayService` e `HudService`.
- Integração Shizuku: `ShizukuEngine` e UserService Binder `ShellService`.
- Injeção de eventos: `Injector`, usando `IInputManager` e HiddenApiBypass.
- Matemática/métricas: `VistaMath`, `Metrics`, `DelayPolicy`.
- Não foi localizado arquivo ou classe chamada GXuco nesta árvore de fontes; preservados todos os arquivos recebidos.

## Registro de problemas

### NX-052-001 — Alto — ShellService pode ficar bloqueado em comando
- Reprodução: solicitar comando que não termina ou demora indefinidamente pela ponte Shizuku.
- Esperado: resposta limitada no tempo.
- Observado no código-base: `waitFor()` sem timeout; leitura de stdout pode bloquear.
- Causa: ausência de timeout e limite de saída.
- Correção: timeout de 8 s, encerramento do processo e saída limitada a 32 KiB.
- Regressão: inspeção estática do fluxo; execução Android pendente.
- Resultado: correção implementada; não validada em dispositivo.

### NX-052-002 — Alto — Perda de Binder não diagnosticada
- Reprodução: serviço Shizuku parar durante ou antes de uma operação.
- Esperado: estado desconectado e erro específico.
- Observado no código-base: Binder guardado sem `DeathRecipient`; retorno de `transact` ignorado.
- Causa: ciclo de vida Binder incompleto e retorno não verificado.
- Correção: `DeathRecipient`, validação `pingBinder`/`transact`, limpeza após falha.
- Regressão: revisão estática; teste com Shizuku real pendente.
- Resultado: implementado; validação real pendente.

### NX-052-003 — Alto — Falhas de injeção ocultadas
- Reprodução: iniciar injetor ou enviar evento em aparelho onde a API oculta falha/recusa.
- Esperado: diagnóstico da causa e não reportar sucesso falso.
- Observado no código-base: exceções de `init()` e `inject.invoke()` descartadas.
- Causa: `catch` silencioso.
- Correção: guardar diagnóstico e verificar retorno booleano da injeção.
- Regressão: inspeção estática; teste de eventos em aparelho pendente.
- Resultado: implementado; validação real pendente.

### NX-052-004 — Bloqueador — Crash durante uso prolongado no jogo
- Reprodução relatada pelo usuário: após algum tempo usando teclas no jogo, NEXUS fecha.
- Esperado: serviços permanecem estáveis e recuperam falhas sem crash.
- Observado: relato do usuário; logcat/stack trace não fornecido.
- Causa: não identificada. Não atribuir causa sem stack trace.
- Correção: pendente; os ajustes desta versão melhoram diagnóstico, mas não comprovam correção do crash.
- Regressão: reproduzir no aparelho e capturar `FATAL EXCEPTION`/tombstone.
- Resultado: NÃO TESTADO / PENDENTE.

### NX-052-005 — Alto — Shizuku autorizado não garante UserService operacional
- Reprodução: Shizuku indica permissão concedida, mas operação falha.
- Esperado: UI separar autorização, conexão do UserService e resultado do comando.
- Observado no código: estado `ok` representa permissão Shizuku, não prova que ShellService esteja ligado.
- Causa: estado de permissão e estado operacional são conceitos distintos.
- Correção: melhorar erros na conexão e execução; indicador UI ainda precisa ser refinado.
- Regressão: testar Shizuku parado, sem permissão, autorizado, Binder morto e comando recusado.
- Resultado: parcialmente tratado; teste real pendente.

### NX-052-006 — Médio — Identificação GXuco não encontrada
- Reprodução: procurar módulo GXuco na árvore recebida.
- Esperado: localizar e preservar o módulo.
- Observado: nenhum arquivo/classe com esse nome encontrado na árvore de fontes inspecionada.
- Causa: nome pode referir-se a recurso com outra identificação ou a pacote diferente.
- Correção: nenhuma remoção/substituição feita; requer esclarecimento do proprietário.
- Teste: inventário de arquivos e busca textual.
- Resultado: não localizado; preservação integral da árvore recebida.

## Testes desta entrega
- Inspeção estática dos arquivos Java, Gradle, Manifest e HTML: realizada.
- Compilação Gradle: NÃO EXECUTADA neste ambiente.
- `testDebugUnitTest`: NÃO EXECUTADO.
- `assembleDebug`: NÃO EXECUTADO.
- Instalação em Android: NÃO EXECUTADA.
- Teste Shizuku real: NÃO EXECUTADO.
- Teste de mapeamento/jogo/ponteiro: NÃO EXECUTADO.
- Teste prolongado/crash: NÃO EXECUTADO.

## Decisão de release
Versão 5.2 é uma revisão técnica candidata para CI, não uma versão declarada estável. Não liberar como concluída enquanto NX-052-004 permanecer sem causa identificada e teste de regressão.

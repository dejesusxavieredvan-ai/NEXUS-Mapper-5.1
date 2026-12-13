# BUGS E AUDITORIA — NEXUS Mapper (base v5.0 → v5.1)

**Leia isto primeiro.** Esta auditoria foi feita **sem Android SDK, sem Gradle, sem rede e sem aparelho**. Portanto:

| O que foi feito | Como | Confiança |
|---|---|---|
| Leitura completa do código nativo (Java), manifest, build, docs e do `index.html` (sem as imagens embutidas) | inspeção estática | alta para o que o código *faz*; não prova o comportamento no aparelho |
| Testes de lógica pura (`VistaMath`, `DelayPolicy`, `AimController`) | JDK 21 + JUnit simulado (mesmos arquivos de teste) | alta para a matemática |
| Suíte web (`tests/web/ui_test.py`, Playwright/Chromium com ponte Android simulada) | automatizado | alta para a interface; **a ponte é simulada** |
| Checagem de sintaxe do `OverlayService.java` | `javac` sem as classes do Android (só erros de símbolo ausente) | média: **não é compilação** |
| **Compilação do APK, instalação, Shizuku, injeção de toque, captura de mouse, HUD, 30 min de uso, jogo** | **NÃO executado** | — |

**Nenhum item abaixo marcado "corrigido" foi validado em aparelho.** O APK desta entrega precisa ser compilado pelo GitHub Actions (instruções em `docs/BUILD.md`).

Legenda de estado: **Validado (auto)** = provado por teste automatizado aqui · **Corrigido (não testado em aparelho)** = mudança feita e revisada, sem prova em aparelho · **Em análise** = causa não confirmada · **Aberto** = não mexido.

## Inventário (o que existe)
Activity `MainActivity` (WebView + ponte JS `Android`), serviços `OverlayService` (bolinha N, captura de mouse/teclado, editor no jogo) e `HudService`, `Injector` (toques via IInputManager + Shizuku), `ShizukuEngine` + `ShellService` (UserService, lista segura de comandos), `Metrics`, `VistaMath`, `DelayPolicy`, `index.html` (6 seções). O APK `app-debug.apk` enviado contém exatamente essas classes e o mesmo `index.html` (MD5 idêntico ao do código-fonte); não contém `AimController` (é novo na v5.1).

### GXuco — NÃO ENCONTRADO
A palavra "GXuco" (e variações `gxu`, `xuc`) **não existe** no código-fonte, no `index.html` nem no APK; aparece só nos documentos de instrução. Nada foi removido, desativado ou renomeado. **Preciso que você diga o que é o GXuco** (nome de qual tela/recurso/arquivo; ou é outro nome para a Vista, o Desempenho, o HUD…). Até lá, tudo foi preservado.

## Bugs e achados

### BUG-001 · Alto · Câmera (Vista) · perde movimento ao cruzar o raio
- **Sintoma/hipótese do relato:** sensibilidade "engasga" em movimento contínuo.
- **Causa (confirmada por leitura de código):** em `Cap.aim()` (v5.0), quando o dedo virtual passava de 20% da menor dimensão da tela, o código levantava o dedo (`inj.up`) e **descartava o movimento daquele evento**; o toque seguinte recomeçava no centro. A cada volta do raio, parte do deslocamento era perdida e o jogo via um "pulo" (up + down).
- **Correção:** nova classe `AimController` (Java puro): injeta o trecho até a borda, reposiciona o dedo no centro e continua com o excedente. A soma injetada = soma recebida.
- **Teste de regressão:** `AimControllerTest.totalInjectedEqualsTotalInputAcrossManyWraps` (5.000 eventos, >10 reposicionamentos). **Passa com a correção; falha num "mutante" que reproduz o comportamento antigo** (somou 14.530 px em vez de 17.780 px, ≈18% perdido nessa simulação sintética).
- **Estado:** **Validado (auto)** para a matemática. **Não validado em aparelho.** O efeito real no jogo depende de como cada jogo trata up/down seguidos.

### BUG-002 · Alto (suspeita forte) · Entrada · amostras históricas do mouse ignoradas
- **Causa provável:** `onCapturedPointerEvent` usava só `getX()/getY()`. Com ponteiro capturado cada amostra é um deslocamento relativo e o Android pode agrupar várias num evento só quando a thread principal atrasa; as `getHistorical*` eram descartadas ⇒ quanto mais lenta a thread, mais movimento perdido ("engasgo").
- **Correção:** soma das amostras históricas + atual.
- **Estado:** **Corrigido (não testado em aparelho).** Não consegui reproduzir nem medir; o agrupamento real depende da versão do Android e do mouse.

### BUG-003 · Médio/Alto · Desempenho · trabalho pesado por evento do mouse
- `scr()` criava `DisplayMetrics` e consultava `DisplayManager` **a cada evento**; `aim()` criava `Params` e `float[]` novos; cada evento faz uma chamada Binder síncrona (injeção) na thread principal.
- **Correção:** tamanho da tela em cache (atualizado em `onConfigurationChanged`), `VistaMath.step(..., out)` sem alocação, centro/raio/parâmetros lidos só quando um novo toque virtual começa.
- **Estado:** **Corrigido (não testado em aparelho)**; **ganho não medido**. A chamada Binder por evento continua (é inerente ao método de injeção) — mover para thread própria é melhoria futura.

### BUG-004 · Crítico · Entrada · toque/tecla preso ao perder o foco
- **Causa (leitura):** `onWindowFocusChanged(false)` não soltava nada. Sem foco o Android não entrega mais `onKeyUp`/botão solto ⇒ joystick, tiro ou toggle podiam ficar pressionados no jogo.
- **Correção:** `releaseAll()` ao perder foco (para mira, lista de toques, callbacks e restaura o modo "segurar").
- **Estado:** **Corrigido (não testado em aparelho).**

### BUG-005 · Alto · Captura do ponteiro · estado inconsistente após liberar/recapturar
- **Causa (leitura):** o app guardava `viewOn` (intenção) mas ignorava `onPointerCaptureChanged`; `last` (botões do mouse) ficava desatualizado ⇒ botão "preso" ou ignorado na próxima captura; mira não era levantada se o sistema retirasse a captura.
- **Correção:** `onPointerCaptureChanged(false)` solta a mira e os botões do mouse que estavam apertados e zera `last`.
- **Estado:** **Corrigido (não testado em aparelho).**
- **Sobre o relato "depois de recapturar a sensibilidade piora":** **causa raiz NÃO confirmada.** BUG-001/002/003/005 são candidatos reais e foram corrigidos, mas não consegui reproduzir a degradação nem medir antes/depois. O teste de 5.000 ciclos captura/solta (`thousandsOfCaptureReleaseCyclesDoNotDrift`) prova que **a lógica da mira não acumula estado** entre ciclos; não prova nada sobre o Android/jogo.

### BUG-006 · Bloqueador (relatado) · Botão de tiro não configura/funciona
- **Causa raiz: AINDA NÃO IDENTIFICADA.** Nada no código prova uma falha única. Achados concretos:
  1. Um controle criado no editor do jogo sem escolher a tecla (diálogo dispensado) fica com `k="?"` e **era descartado em silêncio** ao salvar ⇒ parece "não configurou". **Agora avisa** ("N botão(ões) sem tecla escolhida não foi(ram) salvo(s)").
  2. Botões do mouse só chegam ao app **com o ponteiro capturado** (`onCapturedPointerEvent`). Com a seta solta, o clique vai para o jogo e o tiro mapeado não dispara. É limitação de design/Android, deve ficar explícita na tela.
  3. `last` desatualizado após recaptura (corrigido em BUG-005).
  4. Alguns jogos ignoram toques injetados (limitação da plataforma, sem como contornar).
- **Estado: Em análise — NÃO marcar como corrigido.** Precisa de teste em aparelho com `logcat` e o mouse real. Teste de regressão a executar: mapear "Mouse Esq" → tap, capturar, clicar 100×, verificar DOWN/UP no log do injetor e que nenhum toque fica preso.

### BUG-007 · Alto · Editor do jogo · sem engrenagem ao lado do item
- No editor sobre o jogo só havia "2 toques → escolher tipo". Agora o item selecionado mostra **⚙ (configurar)** e **✕ (remover)**; a ⚙ abre um diálogo só daquele item: trocar tecla/botão, tamanho +/−, tipo, remover e, na Vista, tecla e modo Clique/Segurar. Dois toques no item continuam abrindo "tipo".
- **Limite honesto:** atrasos e sensibilidade (X/Y, suavização…) continuam sendo editados na ⚙ **dentro do app** (tela Editor); o diálogo nativo avisa isso.
- **Estado:** **Corrigido (não testado em aparelho; nem compilado).**

### BUG-008 · Médio · Captura · faltava o modo "segurar"
- Vista agora tem **Clique** (alterna) ou **Segurar** (a tecla inverte a seta enquanto apertada; ao soltar volta ao estado anterior; perder foco restaura). Campo `vs.mode` (`click`|`hold`), com migração segura: perfis antigos assumem `click`.
- **Estado:** interface e persistência **Validadas (auto)** (suíte web: "modo Segurar da Vista salvo no perfil"); lógica nativa **não testada em aparelho**. **Limite:** em modo Segurar a tecla precisa ser do **teclado** (botão do mouse não chega ao app com a seta solta).

### BUG-009 · Alto · Estabilidade · `WindowManager.addView` sem proteção
- `BadTokenException`/`SecurityException` (permissão de sobreposição revogada, tela em transição) derrubavam o serviço e o app. Agora `addWin()` captura, avisa e encerra de forma controlada; falha do overlay inicial para o serviço.
- Também: `load()`/`persist()` engoliam erro (agora avisam); `overlayAsk` não fecha mais o app se nenhuma tela de permissão existir.
- **Estado:** **Corrigido (não testado em aparelho).**
- **Observação:** não consegui reproduzir os "fechamentos inesperados" relatados nem obter `logcat`; estes são os pontos de crash plausíveis encontrados na leitura. **Causa do fechamento relatado: não identificada.** Envie o `logcat` (`adb logcat -b crash`) se voltar a fechar.

### BUG-010 · Médio · HUD · sem distinção de FPS
- O HUD v5.0 mostrava só "TELA xx Hz" (honesto). Agora rotula "Hz (taxa da tela)" e **"FPS DO JOGO: indisponivel"**. Não existe fonte confiável de FPS de outro app sem root; **nenhum número de FPS foi inventado**. A imagem de conceito (FPS 120 / GPU 45%) **não corresponde ao app real**: não há FPS do jogo nem GPU medidos.
- **Estado:** **Corrigido (não testado em aparelho).** FPS da própria interface do NEXUS: **não implementado**.

### BUG-011 · Baixo · Teste web desatualizado
- `home mostra Shizuku autorizado` falhava porque a tela diz "Shizuku conectado!". Teste ajustado. Antes: 57 verificações, 1 falha. Depois: 59, 0 falhas.

### BUG-012 · Baixo · Ícone
- Ícone trocado pela arte `1000003330.png` (launcher, redondo e adaptativo, 5 densidades). **Não conferido em aparelho**; a arte foi reduzida a ~62% no ícone adaptativo para não ser cortada pela máscara.

## Riscos e suspeitas (não reproduzidos)
- **RISK-001 (Médio):** `wm size` aceita qualquer `NNNxNNNN` (3–4 dígitos); um valor absurdo pode deixar a tela inutilizável até `wm size reset`. Sugestão: limitar a presets.
- **RISK-002 (Médio):** `ShizukuEngine.exec` é `synchronized` e segura o lock até 4 s em `ensure()`; `disconnect()` roda na thread principal em `onDestroy` ⇒ possibilidade de ANR ao fechar.
- **RISK-003 (Baixo):** `injectState()` guarda "ok" em cache e só invalida na resposta de permissão; se o Shizuku reiniciar, pode ficar desatualizado.
- **RISK-004 (Baixo):** `allowBackup=true` e `setAllowFileAccess(true)`; a ponte JS só é exposta a conteúdo local e a lista de comandos é restrita (`ShizukuEngine.ALLOW`).
- **RISK-005 (Baixo):** `ShellService` não tem tempo-limite por comando.
- **RISK-006 (Limitação):** a camada de captura é focável (necessário para teclado/captura) e tira o foco do jogo; alguns jogos podem pausar.
- **RISK-007 (Limitação):** cada movimento faz uma injeção Binder síncrona na thread principal; em mouses de 1000 Hz isso pode pesar (ver BUG-003).
- **Não testados:** Shizuku nos 6 estados em aparelho, GXuco (não encontrado), backup/restauração de perfis em aparelho, uso de 30 min, ANR/memória/bateria, rotação, interrupções (chamada), atualização sobre a versão anterior, build Release.

## Matriz de compatibilidade
**Nenhum aparelho/versão de Android foi testado.** O projeto declara minSdk 26 / targetSdk 34; a afirmação "Android 13–16" da imagem de conceito **não foi verificada**.

## Critério de lançamento
**Não recomendo publicar.** Continuam abertos: BUG-006 (bloqueador relatado, causa não identificada), fechamentos inesperados (não reproduzidos) e toda validação em aparelho.

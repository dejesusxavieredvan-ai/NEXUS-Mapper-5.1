# BRIEF TÉCNICO PARA CLAUDE — NEXUS MAPPER
## Pacote-base: v5.0 | Próxima entrega pretendida: v6.0

> Objetivo: evoluir o NEXUS Mapper com um sistema completo e confiável de mapeamento de teclado/mouse, usando GG Mouse Pro e Panda Mouse Pro somente como referências funcionais e de experiência de uso. O NEXUS deve manter sua identidade visual, arquitetura e funções existentes. Não fazer cópia de marca, código, recursos VIP, telas proprietárias ou assets desses aplicativos.

## 1. REGRA PRINCIPAL: PRESERVAR O NEXUS

- Este ZIP contém o projeto-base NEXUS Mapper v5.0.
- Não apagar, substituir ou simplificar recursos existentes do NEXUS.
- Não remover o módulo/integração identificado pelo usuário como **GXuco**. Primeiro localizar no código o que corresponde a esse nome; se a grafia ou identificação não bater, perguntar antes de alterar.
- Preservar perfis, configurações salvas, backup/importação, tema, telas, overlay, Shizuku, HUD e ferramentas existentes.
- Manter a identidade visual NEXUS (paleta escura/neon, componentes e navegação atuais). Não redesenhar como GG Mouse ou Panda Mouse.
- Fazer backup do estado atual antes de qualquer migração de formato.
- Não afirmar que algo funciona sem compilar e testar. Não simular permissões, FPS, conexão Shizuku ou estado de injeção.

## 2. REFERÊNCIAS E LIMITES

Usar GG Mouse Pro e Panda Mouse Pro como referências de categorias de recursos e de interação:
- Editor visual de mapeamento;
- configuração individual por tecla/botão;
- ajustes de sensibilidade e resposta;
- modos de captura/liberação do ponteiro;
- botão de mira/tiro;
- HUD/contador de desempenho;
- perfis e persistência.

Não copiar código, interface pixel a pixel, nome, ícones, sons, textos, elementos gráficos, mecanismos proprietários ou funcionalidades exclusivas VIP. Implementar soluções originais com comportamento equivalente quando tecnicamente permitido. O usuário enviará depois um sprint de referência (prints/vídeos/descrição); não inventar detalhes ausentes nem concluir paridade total antes de receber e analisar esse material.

## 3. EDITOR DE TECLAS E BOTÕES

Revisar e completar o editor para que cada tecla/botão mapeado tenha:
- seleção e edição individual;
- indicação visual clara de que o item está selecionado;
- engrenagem/atalho de configuração visível ao lado da letra ou botão selecionado;
- toque/clique duplo no item para abrir a configuração, conforme o fluxo de UX definido após analisar o sprint;
- opção de alterar tecla associada, posição, tamanho, tipo de ação e parâmetros disponíveis;
- salvar/cancelar explícitos; mudanças em rascunho não devem sobrescrever o perfil até salvar;
- persistência após fechar e reabrir o app, trocar de perfil ou reiniciar o serviço;
- validação para não perder posições nem configurações antigas na migração.

A engrenagem não pode depender de um gesto secreto sem indicação visual. Deve funcionar em telas pequenas e não ficar cortada ou coberta pelo overlay.

## 4. PONTEIRO / SETA: CAPTURAR, LIBERAR E SEGURAR

Implementar e testar estados claros para o ponteiro do mouse:
1. **Alternar com um clique:** um clique captura/prende o ponteiro; outro clique libera/solta. O estado deve ser visível.
2. **Segurar para usar:** enquanto o botão configurado permanecer pressionado, o ponteiro fica no modo de uso/captura; ao soltar, volta ao estado anterior definido.
3. **Liberação rápida:** transição entre capturado e livre deve ocorrer imediatamente, sem travar o input, sem deixar toque pressionado e sem perder eventos.
4. **Estado consistente:** evitar alternância dupla acidental, repetição involuntária, ponteiro preso depois de sair do jogo, ou captura que não possa ser desfeita.
5. **Recuperação:** ao perder foco, pausar, parar overlay ou desconectar Shizuku, liberar todos os ponteiros/toques ativos com segurança.

Não presumir que “seta presa” e “seta livre” são o mesmo que esconder/mostrar o cursor do Android. Verificar o comportamento real do dispositivo e documentar limites da API/Android.

## 5. BOTÃO DE ATIRAR — BUG PRIORITÁRIO

O botão de atirar atualmente não está configurando/funcionando corretamente segundo o usuário. Tratar como bug bloqueador:
- rastrear o fluxo desde a tecla física/mouse até o evento de toque injetado;
- verificar DOWN, MOVE, UP, cancelamento, IDs multitouch e liberação em todos os caminhos;
- confirmar que o botão selecionado realmente grava a coordenada e o perfil corretos;
- garantir que o botão não fique visualmente configurado mas sem ação;
- garantir que não permaneça pressionado depois de soltar, trocar de tela, interromper o serviço ou ocorrer exceção;
- testar botão de tiro com toque simples, pressão contínua e repetição apenas se a configuração oferecer essa opção;
- apresentar erro útil se a injeção for bloqueada ou Shizuku não estiver disponível.

Não mascarar falhas de injeção. Registrar diagnóstico sem dados pessoais.

## 6. SENSIBILIDADE E MOVIMENTO 360°

Bug relatado: ao liberar e capturar novamente a seta, a sensibilidade começa estável em 360°, mas depois passa a travar/engasgar.

Investigar antes de ajustar números:
- ciclo de vida do ponteiro e estado de captura/liberação;
- delta de movimento, coordenadas absolutas/relativas e escala da tela;
- acumulação/zeragem de deltas e timestamps;
- frequência de eventos e trabalho feito na thread de UI;
- sincronização entre eventos de mouse, overlay, WebView e injetor;
- smoothing, aceleração, ganho, dead zone e limites;
- perda/duplicação de eventos e multitouch;
- GC/alocações repetidas e bloqueios/sleeps no caminho crítico.

Requisitos:
- sensibilidade configurável por perfil e, se suportado, por jogo;
- resposta consistente em movimento curto e longo;
- transição de captura/liberação sem saltos de sensibilidade;
- sem degradação progressiva após vários ciclos;
- controles de sensibilidade explicados e com valores persistidos;
- não aplicar “correção” que aumente a sensibilidade artificialmente ou esconda o travamento.

Criar testes automatizados para a matemática de sensibilidade e testes manuais com registro de latência/intervalo de eventos. Não prometer 360° perfeito sem medir e validar.

## 7. ESTABILIDADE: APP ESTÁ FECHANDO

O app está encerrando inesperadamente. Prioridade alta:
- reproduzir o fechamento e obter Logcat/stack trace;
- revisar exceções em WebView/JavaScript bridge, serviços de overlay/HUD, WindowManager, Shizuku e injeção;
- tratar `BadTokenException`, `SecurityException`, `DeadObjectException`, desconexão de binder, serviço encerrado e Activity recriada;
- evitar chamadas a views depois de `onDestroy`;
- garantir limpeza de callbacks, threads, listeners, views e eventos de toque;
- impedir loops de reinicialização ou múltiplas instâncias do overlay;
- manter estado/perfis ao recuperar de falha;
- mostrar mensagem de erro acionável, sem fechar silenciosamente.

Não engolir exceções críticas com `catch` vazio. Registrar stack trace técnico em modo diagnóstico e apresentar mensagem segura ao usuário.

## 8. FPS / HUD

O NEXUS já contém um HUD com métricas de CPU, RAM, temperatura e Hz da tela. Preservar essa função e melhorar a apresentação.

Separar rigorosamente:
- **Hz/refresh rate:** taxa de atualização do display;
- **FPS do NEXUS:** taxa de quadros da própria interface, se medida;
- **FPS real do jogo:** só exibir se existir fonte técnica válida e testada para o jogo/dispositivo.

Não chamar 90 Hz de “90 FPS do jogo”. Não inventar nem estimar FPS sem indicar que é estimativa. Se não houver API confiável sem root, mostrar “indisponível” e explicar. HUD configurável, leve, arrastável, recolhível e com atualização sem travar o mapeamento.

## 9. SHIZUKU E GXUCO

- Preservar o fluxo de autorização Shizuku já existente na base.
- Verificar binder, permissão, UserService, desconexões e liberação de recursos.
- Não assumir que Shizuku equivale a root.
- Não ampliar comandos privilegiados sem necessidade e sem revisão de segurança.
- Preservar GXuco como solicitado; localizar o módulo exato e testar integração antes de tocar nele.
- Se uma função depender de root, Shizuku iniciado por ADB ou versão específica do Android, explicar e validar no aparelho.

## 10. ARQUITETURA DA BASE (PARA ORIENTAR A REVISÃO)

O projeto v5 é Android Java com interface WebView:
- `app/src/main/assets/index.html`: UI principal;
- `MainActivity.java`: Activity e ponte JavaScript/Android;
- `OverlayService.java`: bolha, captura de mouse/teclado, editor no jogo, botões e delays;
- `Injector.java`: injeção multitouch via IInputManager/Shizuku;
- `ShizukuEngine.java` e `ShellService.java`: autorização e UserService;
- `HudService.java`: HUD flutuante;
- `Metrics.java`: métricas;
- `VistaMath.java` e `DelayPolicy.java`: lógica de câmera/delays com testes unitários;
- `docs/`: arquitetura, auditoria, testes, pendências e build.

Leia o código e os documentos antes de modificar. Não confiar apenas neste resumo; confirmar cada ponto na implementação real.

## 11. PLANO DE EXECUÇÃO RECOMENDADO

Fase A — Auditoria:
1. Compilar a base v5 sem mudanças e guardar o resultado.
2. Mapear todos os recursos atuais e identificar GXuco.
3. Reproduzir botão de tiro, engrenagem ausente, bug de sensibilidade e fechamento.
4. Coletar logs e identificar causa raiz.
5. Analisar o sprint de referência do usuário quando for enviado.

Fase B — Correções críticas:
1. Estabilidade/fechamentos.
2. Pipeline de input e botão de tiro.
3. Captura/liberação/hold do ponteiro.
4. Engrenagem e editor por tecla.
5. Sensibilidade 360° e consistência após ciclos.

Fase C — Melhorias:
1. Controles avançados por botão.
2. Perfis e persistência/migração.
3. HUD e contador FPS tecnicamente verdadeiro.
4. Polimento visual mantendo identidade NEXUS.

Fase D — Validação:
1. Build Debug e Release no GitHub Actions.
2. Testes unitários e instrumentados disponíveis.
3. Teste real com mouse/teclado compatíveis.
4. Teste em jogo e troca de foco.
5. Teste com Shizuku autorizado, desligado e desconectado.
6. Teste de 30 minutos e repetição de captura/liberação para procurar degradação.
7. Verificar que nenhum recurso antigo foi removido.

## 12. CRITÉRIOS DE ACEITAÇÃO (NÃO MARCAR COMO CONCLUÍDO SEM EVIDÊNCIA)

- [ ] APK compila em Debug e Release.
- [ ] App não fecha durante navegação, abrir/fechar editor, iniciar/parar overlay e HUD.
- [ ] Engrenagem aparece ao lado do item selecionado e abre as opções corretas.
- [ ] Botão de tiro injeta toque no ponto salvo e sempre libera ao soltar.
- [ ] Clique alterna captura/liberação do ponteiro.
- [ ] Pressionar e segurar mantém o modo escolhido; soltar retorna corretamente.
- [ ] Repetir captura/liberação muitas vezes não degrada a sensibilidade.
- [ ] Movimento 360° não apresenta travamento progressivo no teste documentado.
- [ ] Configurações sobrevivem a reinício e troca de perfil.
- [ ] GXuco e demais recursos existentes continuam presentes e testados.
- [ ] HUD distingue Hz da tela de FPS real do jogo.
- [ ] Shizuku indisponível gera aviso claro, sem crash.
- [ ] Relatório lista dispositivo, Android, versão, passos, resultado e limitações.

## 13. ENTREGA ESPERADA DO CLAUDE

Entregar:
- projeto-fonte completo atualizado;
- ZIP do projeto;
- APK Debug para teste;
- APK Release, se assinatura estiver configurada;
- changelog;
- relatório de auditoria com arquivos alterados;
- lista de testes executados e resultados;
- lista de limitações conhecidas;
- instruções de instalação e permissões.

Antes de substituir arquivos, explicar quais serão alterados. Não remover nada para “simplificar”. Se uma mudança exigir decisão do usuário ou depender do sprint de referência, parar e perguntar.

## 14. MENSAGEM DIRETA PARA O CLAUDE

CLAUDE, leia este brief inteiro e audite o projeto NEXUS Mapper v5 incluído no ZIP. Quero uma evolução real do NEXUS, não uma cópia do GG Mouse Pro/Panda Mouse Pro. Preserve toda a identidade e as funções atuais, incluindo GXuco. Corrija primeiro os bugs relatados: botão de tiro que não funciona, engrenagem de configuração ausente ao lado das teclas, captura/liberação/hold do ponteiro, sensibilidade 360° que começa estável e depois trava, e encerramentos inesperados do app. Depois implemente recursos avançados equivalentes em conceito aos mapeadores de referência, sem copiar código, assets, marca ou recursos VIP. Vou enviar um sprint de capturas/vídeos do GG Mouse Pro depois; use esse material para refinar os comportamentos e não invente detalhes antes dele. Não declare concluído sem build e testes reais. Entregue fonte, ZIP, APK, changelog e relatório de testes. Preserve backups e explique cada alteração.


## 15. AUDITORIA COMPLETA ANTES DE LANÇAR

Leia e cumpra integralmente `docs/AUDITORIA_COMPLETA_OBRIGATORIA.md`. A lista de sintomas deste brief não é exaustiva. Faça auditoria de todo o ZIP, descubra bugs adicionais, reproduza-os, registre evidências, priorize severidade, corrija e execute testes de regressão. Entregue `docs/BUGS_E_AUDITORIA.md`. Não declare o app pronto nem recomende publicação com bugs bloqueadores, críticos ou altos conhecidos sem decisão explícita e documentada.

# AUDITORIA COMPLETA OBRIGATÓRIA — NEXUS MAPPER

## Ordem obrigatória para o CLAUDE

Antes de implementar recursos novos ou preparar qualquer lançamento, faça uma revisão técnica de TODO o projeto ZIP, não apenas dos bugs já relatados pelo usuário. O objetivo é descobrir defeitos desconhecidos, riscos de estabilidade, problemas de segurança, incompatibilidades e regressões.

**Não presumir que a lista de bugs do usuário é a lista completa.** Ela contém sintomas relatados, não um diagnóstico completo. O CLAUDE deve inspecionar o código, executar o app, reproduzir problemas e criar uma lista própria de bugs com evidências.

## 1. Inventário e revisão de código

- Mapear módulos, Activities, Services, BroadcastReceivers, permissões, WebView, bridges JavaScript, assets, recursos, dependências e workflows de build.
- Localizar código morto, caminhos não utilizados, TODO/FIXME, tratamento de exceções vazio, chamadas inseguras e duplicação de serviços/listeners.
- Revisar ciclo de vida de Activity/Service, threads, handlers, callbacks, timers, listeners, memória e liberação de recursos.
- Verificar compatibilidade entre versões Android suportadas e dependências usadas.
- Conferir manifest, exported components, permissões mínimas necessárias, intents e configurações de rede.
- Revisar armazenamento local, importação/exportação, migração e integridade dos perfis.
- Inspecionar todas as telas e fluxos, inclusive estados vazios, erros, permissões negadas e ausência de serviços externos.

## 2. Matriz de testes obrigatória

Executar e registrar, no mínimo:

### Inicialização e navegação
- Instalação limpa, primeira abertura, abertura subsequente e atualização sobre versão anterior.
- Navegação entre todas as telas, voltar, rotação quando suportada, Activity recriada e retorno do segundo plano.
- Abrir/fechar diálogos, menus, editor e configurações repetidamente.
- Verificar tela preta/branca, travamentos, elementos cortados, sobreposições e toques que não respondem.

### Mapeador e entrada
- Criar, editar, mover, redimensionar, salvar, cancelar e apagar mapeamentos.
- Testar cada tipo de tecla/botão suportado e combinações simultâneas.
- Verificar eventos pressionar/soltar, repetição, cancelamento, perda de foco e troca de aplicativo.
- Testar botão de tiro, engrenagem, clique duplo, captura/liberação/hold do ponteiro.
- Confirmar que nenhum toque ou botão fica preso após erro, pausa, saída do jogo ou encerramento do serviço.
- Testar limites de coordenadas, densidades, resoluções e orientação.

### Sensibilidade e câmera
- Testes matemáticos unitários para conversão de coordenadas, deltas, escala e sensibilidade.
- Testar movimentos curtos/longos, movimentos circulares e ciclos repetidos de captura/liberação.
- Medir degradação, perda/duplicação de eventos, latência e variação ao longo do tempo.
- Não declarar “360° estável” sem protocolo e resultados reproduzíveis.

### Overlay e HUD
- Iniciar, mover, recolher, expandir e encerrar cada overlay.
- Verificar permissões, WindowManager, foco, camadas, conflitos com teclado e mouse.
- Testar atualização do HUD sem bloquear o input nem consumir recursos excessivos.
- Distinguir Hz da tela, FPS da interface e FPS do jogo; não inventar métricas.

### Shizuku e integrações
- Testar Shizuku instalado/iniciado, sem iniciar, permissão concedida, negada, revogada e serviço desconectado.
- Testar GXuco e identificar exatamente o módulo correspondente antes de alterar.
- Testar falha de integração sem crash e com mensagem compreensível.
- Validar limpeza de binder, UserService, listeners e recursos ao desconectar.

### Dados e perfis
- Criar múltiplos perfis, alternar, fechar e reabrir o app, reiniciar aparelho e atualizar versão.
- Testar backup, restauração, dados inválidos, arquivo corrompido e migração de esquema.
- Confirmar que nenhuma configuração é perdida ou sobrescrita silenciosamente.

### Desempenho e estabilidade
- Teste contínuo de pelo menos 30 minutos, repetindo os principais fluxos.
- Observar ANR, crashes, uso de memória, CPU, temperatura e consumo de bateria.
- Repetir testes após muitas aberturas/fechamentos de editor, overlay e HUD.
- Testar interrupções: chamada/notificação, troca de app, bloqueio/desbloqueio e perda de serviço.

### Segurança e privacidade
- Revisar permissões, componentes exportados, bridge JavaScript, comandos privilegiados e dados armazenados.
- Garantir que comandos recebidos da interface sejam validados e restritos ao necessário.
- Não registrar tokens, credenciais, conteúdo privado ou dados sensíveis em logs.
- Remover segredos e chaves de assinatura do repositório.

### Build e distribuição
- Build Debug e Release limpos no CI.
- Verificar dependências, warnings, falhas de lint e testes.
- Conferir assinatura, versionCode/versionName, package ID, ícones, nome do app e artefatos.
- Instalar o APK gerado em aparelho real e validar abertura, permissões e atualização.
- Verificar que o artefato publicado é exatamente o commit revisado.

## 3. Registro de bugs

Criar `docs/BUGS_E_AUDITORIA.md` e manter cada achado neste formato:

| Campo | Obrigatório |
|---|---|
| ID | Identificador único, ex. BUG-001 |
| Severidade | Bloqueador / Crítico / Alto / Médio / Baixo |
| Área | Tela, módulo ou serviço |
| Sintoma | O que acontece |
| Reprodução | Passos exatos |
| Esperado | Comportamento correto |
| Obtido | Comportamento observado |
| Evidência | Logcat, stack trace, vídeo, screenshot ou teste |
| Causa raiz | Só preencher depois de investigar |
| Correção | Mudança aplicada |
| Teste de regressão | Como provar que foi corrigido |
| Estado | Aberto / Em análise / Corrigido / Validado |

Não registrar suposição como causa raiz. Separar bugs reproduzidos de suspeitas e limitações da plataforma.

## 4. Priorização e bloqueio de lançamento

- **Bloqueador/Crítico:** crash frequente, perda/corrupção de perfis, input preso, falha grave de segurança, função principal inutilizável. Impede lançamento.
- **Alto:** recurso principal quebrado, falha recorrente ou regressão importante. Corrigir antes de lançamento público.
- **Médio:** problema com alternativa razoável, mas deve ser planejado e documentado.
- **Baixo:** cosmético ou caso raro, pode entrar no backlog se não comprometer uso.

Não liberar versão pública com bugs bloqueadores, críticos ou altos conhecidos sem decisão explícita e documentada do responsável pelo produto. Não ocultar bugs conhecidos para marcar a versão como pronta.

## 5. Relatório de auditoria antes de desenvolvimento

Antes de fazer grandes alterações, entregar:
1. Inventário de módulos e funcionalidades existentes.
2. Lista de bugs reproduzidos com evidências.
3. Lista de riscos/suspeitas que precisam de teste.
4. Matriz de compatibilidade testada.
5. Resultado de build, lint e testes existentes.
6. Plano de correção priorizado.
7. Arquivos que pretende modificar e justificativa.

Depois das correções, atualizar o relatório com:
- bugs corrigidos;
- testes executados;
- resultados reais;
- bugs ainda abertos;
- limitações conhecidas;
- riscos aceitos e motivo.

## 6. Critério de qualidade para lançamento

A versão só pode ser recomendada para lançamento quando:
- não houver bugs bloqueadores/críticos/altos conhecidos sem decisão explícita;
- os fluxos principais forem testados em dispositivo real;
- os testes de regressão passarem;
- o app sobreviver ao teste prolongado sem crash/ANR;
- perfis e configurações persistirem corretamente;
- as integrações opcionais falharem de forma controlada;
- o APK final corresponder ao código auditado;
- houver relatório honesto de bugs restantes e limitações.

**A meta não é prometer um aplicativo sem nenhum bug — isso não é realista. A meta é descobrir e corrigir os defeitos importantes cedo, reduzir riscos, testar regressões e nunca publicar fingindo que problemas conhecidos não existem.**

# INSTRUÇÕES DE TRABALHO — CLAUDE / NEXUS MAPPER

## Arquivos deste pacote

- O projeto NEXUS Mapper original está preservado na pasta `NEXUS-Mapper-nexus-v3/`.
- Os dois vídeos de referência estão em `referencias/`.
- O relatório de auditoria existente e os briefs anteriores também foram preservados.
- Leia primeiro este documento e, em seguida, leia integralmente os documentos de auditoria e brief já existentes em `NEXUS-Mapper-nexus-v3/docs/`.

## Regra de preservação

Este pacote deve ser tratado como a base original de trabalho. **Não apague, substitua, simplifique ou descarte arquivos e funcionalidades existentes.** Antes de alterar código, faça inventário e auditoria. Preserve especialmente o módulo GXuco até identificar sua função, dependências e integração. Não substitua o aplicativo por protótipo, mock ou demonstração visual.

## Vídeos — assistir integralmente antes de implementar

Assista aos dois vídeos completos, do início ao fim, antes de começar as alterações:
1. `referencias/1000003499_GG-MOUSE-PRO-REFERENCIA.mp4`
2. `referencias/1000003497_GG-MOUSE-PRO-REFERENCIA.mp4`

Use-os somente para entender comportamentos e fluxos. Não copie identidade visual, marca, logotipo, nome, imagens ou elementos proprietários do GG Mouse Pro ou Panda Mouse Pro. O NEXUS deve manter identidade própria.

## Objetivo

Assuma a responsabilidade técnica de analisar, corrigir e evoluir o projeto NEXUS Mapper. Faça o trabalho em etapas: (1) auditoria completa, (2) correções, (3) implementação das melhorias compatíveis, (4) testes, (5) entrega documentada.

### 1. Identidade visual

Preserve o visual atual do NEXUS: organização, cores, elementos e recursos existentes. Nos vídeos há um ícone circular/flutuante com a letra G. No NEXUS, substitua essa referência pela letra **N**, em apresentação original e coerente com a identidade atual. Mantenha a mesma função/posição operacional do controle, mas não copie a aparência proprietária dos aplicativos de referência.

### 2. Análise dos vídeos e funcionalidades

Observe, além dos itens abaixo, todos os outros comportamentos relevantes demonstrados:
- Painel flutuante durante o jogo; abertura e fechamento.
- Organização, adição e configuração dos componentes de mapeamento.
- Configuração individual de teclas e botões.
- Sensibilidade, mira e movimentação.
- Botões de ação, disparo e demais comandos.
- Salvamento e carregamento das configurações.
- Interação entre painel de configuração e partida.

Implemente equivalentes somente quando forem tecnicamente compatíveis com a arquitetura e com as permissões disponíveis no Android. Explique limitações reais da plataforma.

### 3. Configuração individual

Cada componente de mapeamento deve ter configuração própria:
- Ícone de engrenagem visível ao lado do identificador.
- Dois toques no componente abrem sua configuração individual.
- As alterações pertencem apenas ao componente selecionado.
- Permitir editar, reposicionar, remover e configurar.
- Salvar e restaurar corretamente as alterações.

### 4. Captura e liberação do ponteiro

Investigue tecnicamente:
- Captura por clique e liberação rápida.
- Recaptura sem reiniciar o aplicativo.
- Modo de manter pressionado para ativar, quando aplicável.
- Alternância confiável entre controle do jogo e interação com a interface.
- Prevenção de travamentos, perda de foco e captura indevida.

Há um defeito relatado: depois de liberar e capturar novamente o ponteiro, a sensibilidade fica irregular, com movimentos engasgando ou falhando. Investigue a causa real no tratamento de eventos de entrada, foco, estado do ponteiro, sincronização, ciclo de vida dos serviços e demais pontos envolvidos. Não esconda o defeito com animação ou ajuste visual; corrija a causa técnica e documente evidências.

### 5. Botão de disparo

Investigue por que não configura/funciona corretamente. Verifique recebimento do evento de toque, persistência, posição, área de interação, conflitos com outros componentes e funcionamento depois de fechar/reabrir o painel. Teste o comportamento real; a simples exibição do botão não comprova funcionamento.

### 6. Auditoria completa

Audite o ZIP inteiro: estrutura, código, dependências, serviços, permissões, interfaces, integração entre módulos e fluxo de execução. Não limite a auditoria aos sintomas relatados. Verifique no mínimo:
- Inicialização e encerramento.
- Navegação entre todas as telas.
- Componentes de mapeamento.
- Eventos de teclado e mouse.
- Captura/liberação do ponteiro.
- Sensibilidade e movimentação em 360 graus.
- Botão de disparo.
- Painel flutuante e sobreposições.
- HUD e contador de FPS.
- Shizuku e permissões.
- Módulo GXuco e suas dependências.
- Salvamento/restauração de perfis.
- Compatibilidade Android.
- Memória, estabilidade e serviços em segundo plano.
- Gradle, dependências e erros de compilação.
- Encerramentos inesperados.

**Não remova, desative ou substitua o GXuco** antes de identificar sua finalidade e verificar suas dependências. Preserve a implementação e a compatibilidade com os demais recursos.

### 7. HUD e FPS

Corrija o HUD sem inventar números. Diferencie claramente:
- Taxa de atualização da tela (Hz).
- FPS renderizado pelo próprio aplicativo.
- FPS real do jogo, somente se existir fonte confiável para medi-lo.

Se o Android não permitir medir o FPS real de determinado jogo, informe isso claramente na interface. Não apresente estimativas como medições reais.

### 8. Estabilidade

Investigue encerramentos inesperados no projeto inteiro: logs, exceções, serviços, permissões, ciclo de vida, recursos e conflitos entre módulos. Teste abertura, uso prolongado, navegação, entrada/saída de jogos e retorno ao aplicativo. Não declare estabilidade com base em uma única abertura.

### 9. Relatório obrigatório

Crie e mantenha `NEXUS-Mapper-nexus-v3/docs/BUGS_E_AUDITORIA.md`. Para cada problema, registre:
- ID único.
- Gravidade: bloqueador, crítico, alto, médio ou baixo.
- Área afetada.
- Passos para reproduzir.
- Comportamento esperado e observado.
- Evidências/logs.
- Causa identificada (ou “ainda não identificada”).
- Correção realizada ou pendente.
- Teste de regressão.
- Resultado do teste.

Não esconda problemas. Não marque como corrigido o que não foi testado. Não declare o projeto concluído enquanto houver problemas bloqueadores, críticos ou altos sem decisão documentada.

### 10. Preservação e mudanças

Antes de modificar:
- Examine a estrutura completa.
- Identifique recursos implementados, funcionando e quebrados.
- Mapeie dependências e integrações.
- Preserve recursos existentes que funcionam.

Não remova funcionalidades por conveniência. Não altere desnecessariamente o HTML original, a interface ou recursos funcionais. Se uma mudança estrutural for indispensável, justifique e preserve compatibilidade sempre que possível.

### 11. Testes obrigatórios

Execute e documente, conforme o ambiente permitir:
- Compilação completa.
- Inicialização.
- Todas as telas.
- Componentes e configurações individuais.
- Captura/liberação e estabilidade da sensibilidade após recaptura.
- Botão de disparo.
- Painel flutuante.
- Persistência dos perfis.
- Shizuku.
- GXuco.
- HUD e leituras de desempenho.
- Estabilidade em uso prolongado.

Se não houver dispositivo Android real, declare explicitamente quais testes não puderam ser validados em dispositivo. Diferencie testes automatizados, inspeção estática, emulador e dispositivo físico. Nunca invente resultados ou evidências.

### 12. Entrega

Entregue:
1. Projeto completo atualizado.
2. Código-fonte organizado.
3. APK compilado, se o ambiente permitir.
4. ZIP completo do projeto.
5. Relatório de auditoria/bugs atualizado.
6. Lista de funcionalidades implementadas.
7. Lista de problemas corrigidos.
8. Lista de pendências.
9. Evidências dos testes.
10. Instruções claras de compilação e instalação.

## Regra final

O NEXUS precisa funcionar — não basta uma interface bonita. Mantenha sua identidade e seus recursos atuais; aproveite os comportamentos úteis dos vídeos sem copiar os aplicativos de referência. Trabalhe por etapas e seja rigorosamente transparente sobre o que foi e não foi validado.

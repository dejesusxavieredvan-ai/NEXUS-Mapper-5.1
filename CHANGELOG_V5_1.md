# NEXUS Mapper v5.1 (auditoria) — versionCode 6

Ver `docs/BUGS_E_AUDITORIA.md` para o que foi e o que NÃO foi validado. Compilação Android não executada nesta etapa.

**Adicionado**
- `AimController` (mira sem perder movimento ao reposicionar o dedo) + `AimControllerTest` (6 casos).
- Engrenagem ⚙ e ✕ ao lado do item selecionado no editor do jogo; diálogo de configuração individual.
- Vista: modo Clique/Segurar (`vs.mode`), na tela do app e no editor do jogo.
- HUD: rótulo "Hz (taxa da tela)" e "FPS DO JOGO: indisponivel".
- Novo ícone do aplicativo (arte NEXUS Mapper enviada).

**Corrigido (sem prova em aparelho)**
- Perda de movimento ao cruzar o raio; amostras históricas do mouse; toques/teclas presos ao perder foco; estado da captura de ponteiro; proteção de `addView`; erros de salvar/ler sem aviso; permissão de sobreposição sem tela de destino.
- Desempenho: tamanho da tela em cache e sem alocações por evento.

**Preservado:** todos os recursos, perfis, formato de perfil (campo novo opcional `vs.mode`), Shizuku, HUD, Desempenho, Dispositivo, Vista, atrasos, backup/importação.

# O que NÃO foi possível verificar / ainda não existe
* **Não compilei o APK no ambiente de desenvolvimento** (sem Android SDK). O Java foi checado por sintaxe e a lógica pura por testes; a compilação real acontece no GitHub Actions. Se o build falhar, o texto do erro dá a correção.
* **Nada foi testado num aparelho real** (injeção de toques, captura de mouse, `cmd game`, `wm`, leitura de `/proc/stat` via Shizuku). Cada capacidade mostra estado real em *Dispositivo → Capacidades*; o que falhar aparece como "Erro" com a mensagem.
* **Otimização (Desempenho):** *Limpar RAM* (`am kill-all`, com RAM livre medida antes/depois), os 4 modos (Modo de jogo do sistema + trava de taxa de atualização `min/peak_refresh_rate`) e o limite por taxa da tela são reais via Shizuku. Samsung/One UI pode ignorar `peak_refresh_rate`; a tela mostra o valor lido de volta. Não existe limitador de FPS interno do jogo sem root, e a qualidade gráfica interna do jogo não é controlável de fora.
* **FPS de outros jogos** não é medido (só o FPS da tela do NEXUS). **GPU** vem do WebGL da WebView.
* Idioma: só português. Ícone foi gerado da referência fornecida (arte única, sem camadas separadas).
* Fora de escopo nesta versão: macros com sequência de toques, controle de videogame, giroscópio, mapeamento global/Android TV.

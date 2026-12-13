# Fase 0 · Auditoria do repositório (NEXUS-Mapper-main.zip)

**Stack:** Gradle (AGP 8.5.2, Gradle 8.7 no Actions), Java 17, minSdk 26 / targetSdk 34, sem Kotlin. Interface = WebView carregando `assets/index.html`. Dependências: Shizuku api/provider 13.1.5, HiddenApiBypass 4.3.

| Arquivo | Papel | Situação encontrada |
|---|---|---|
| `MainActivity.java` | WebView + ponte JS | Só permissões e start/stop. Sem estado fino do Shizuku, sem métricas, sem dispositivo |
| `OverlayService.java` | Bolinha N, captura de teclado/mouse, editor no jogo | Funcional; sem delay por tecla; Vista sem X/Y independentes |
| `Injector.java` | Injeção multitouch via Shizuku | Mantido sem mudanças |
| `ShellService.java` | UserService do Shizuku (shell) | **Existia mas não era usado por nada.** Agora é o executor da lista segura (`ShizukuEngine`) |
| `assets/index.html` | Interface | Abas antigas (Painel/Sensib./Teclas/Jogos/Temas); métricas e modos de desempenho **simulados** |
| `build.yml` | Actions | Ações antigas (Node 20, aviso amarelo), sem testes |
| ícone | `mipmap-xxxhdpi` | Ícone do cursor, não o do NEXUS |

**Problemas reais corrigidos:** "Limpar RAM" (número sorteado) e modos/limite de FPS (só guardavam o valor) não faziam nada no sistema; agora executam comandos reais via Shizuku e mostram o resultado medido; sensibilidade da câmera estava espalhada (Sensib. + Mouse) e agora vive só na engrenagem da Vista; `ShellService` órfão passou a ser usado; sem testes automatizados.

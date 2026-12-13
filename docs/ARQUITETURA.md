# Arquitetura

```
index.html (UI, 6 seções)  <—Bridge JS—>  MainActivity
                                              ├─ ShizukuEngine  (estado real, lista segura, log) ── ShellService (UserService do Shizuku)
                                              ├─ Metrics        (RAM, bateria, Hz, CPU via /proc/stat)
                                              ├─ OverlayService (bolinha N, captura mouse/teclado, editor no jogo, Vista, delays)
                                              │     ├─ Injector     (toques multitouch via IInputManager com ShizukuBinderWrapper)
                                              │     ├─ DelayPolicy  (regras puras de delay — testadas)
                                              │     └─ VistaMath    (conta da câmera — testada)
                                              └─ HudService     (HUD flutuante com métricas reais)
```
* **Perfil ativo** vai para `SharedPreferences("nx")["map"]` (JSON). O editor do jogo grava no mesmo JSON e sobe `rev`; a interface compara `rev` ao voltar e pergunta antes de sobrescrever alterações não salvas.
* **Perfis, tema e ajustes** ficam em `localStorage["nexus3"]` (migra o formato antigo `nexus`). Backup automático em `nexus3_bak` antes de excluir/importar.
* **Rascunho:** o editor trabalha numa cópia (`W`); só **Salvar** grava no perfil.
* **Shizuku:** estados reais `notinstalled | notstarted | needperm | denied | ok | unavailable`. Comandos permitidos: ver `ShizukuEngine.ALLOW` (leituras, `wm size/density`, `cmd game`). Tudo é registrado no log da tela Dispositivo.

# NEXUS Mapper v5.0

Mapeador de teclado e mouse para jogos no Android, via Shizuku. Interface em WebView (`app/src/main/assets/index.html`) + código nativo Java (sobreposição, captura de mouse, injeção de toques, HUD).

* Versão: 5.0 · minSdk 26 · targetSdk 34 · Java 17 · Gradle 8.7
* Documentação: `docs/` (auditoria, arquitetura, formato de perfil, build, testes, pendências)
* APK: GitHub Actions → aba **Actions** → *Build APK* → artifact `NexusMapper-apk`

## Correções da v5.0
- Recebe o resultado da solicitação de permissão do Shizuku e atualiza a interface.
- Atualiza o estado ao voltar do app Shizuku e após carregar a WebView.
- Desconecta o serviço de shell de forma controlada ao encerrar a Activity.
- Identifica desconexões do UserService no registro de operações.
- Usa tag estável e versão nova para o UserService, evitando reutilizar uma instância antiga.


## Versão 5.2
Consulte `CHANGELOG_V5_2.md` e `docs/BUGS_E_AUDITORIA.md`. Esta é uma revisão candidata; testes em dispositivo real ainda são necessários.

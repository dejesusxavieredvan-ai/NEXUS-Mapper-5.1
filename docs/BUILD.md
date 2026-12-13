# Build e Actions
* Push em qualquer branch → `Build APK`: `gradle testDebugUnitTest` + `gradle assembleDebug` → artifact `NexusMapper-apk` (APK debug assinado com a chave de debug).
* Ações: checkout@v7, setup-java@v5, setup-gradle@v6, upload-artifact@v7 (sem aviso de Node 20). O Android SDK vem no runner.
* **APK release assinado (opcional):** crie 4 *secrets* no repositório (`KEYSTORE_BASE64` = `base64 -w0 sua.jks`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`) e rode manualmente *Release assinado (manual)*. Sem os segredos o fluxo falha com mensagem clara. **Nunca** commite a keystore.
* Falha de build: baixe o artifact `relatorio-de-testes` (só aparece se um teste falhar) ou copie o texto do erro vermelho.

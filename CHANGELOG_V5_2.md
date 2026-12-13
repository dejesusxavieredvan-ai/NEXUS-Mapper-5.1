# NEXUS Mapper 5.2

## Alterações desta revisão
- Atualizado `versionCode` para 6 e `versionName` para 5.2.
- Shizuku UserService: limite de 8 segundos por comando, encerramento forçado de processo expirado e limite de saída para evitar bloqueios/consumo excessivo de memória.
- ShizukuEngine: acompanha morte do Binder, valida retorno de `transact`, melhora mensagens de erro e limpa a ligação após timeout/interrupção.
- Injector: deixa de descartar silenciosamente falhas de inicialização/injeção e passa a guardar diagnóstico técnico.
- OverlayService: mensagem de falha de inicialização passa a apresentar a causa fornecida pelo injetor.

## Limitações e validação
- Esta revisão foi preparada a partir do código-fonte do pacote recebido.
- Não houve execução em dispositivo Android real nesta sessão; captura/recaptura do ponteiro, compatibilidade com jogos, autorização Shizuku em aparelho e estabilidade prolongada permanecem pendentes de validação real.
- A compilação Android não foi executada neste ambiente; não declarar APK validado até o GitHub Actions concluir `testDebugUnitTest` e `assembleDebug`.
- O código recebido não contém um módulo/arquivo identificável com o nome GXuco. Nenhum arquivo foi removido por esse motivo; confirmar com o responsável se GXuco é um nome de recurso interno ou de outro pacote.

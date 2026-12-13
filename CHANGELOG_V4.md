# NEXUS Mapper v4.0

## Shizuku
- Implementado `OnRequestPermissionResultListener` com código de solicitação próprio.
- A interface recebe atualização após concessão/negação da permissão.
- Estado é atualizado ao retornar do Shizuku e ao terminar o carregamento da WebView.
- Registro da conexão inclui falhas e desconexões do UserService.
- UserService usa tag estável e versão 2 para evitar reaproveitamento de serviço antigo.

## Versão
- `versionCode`: 4
- `versionName`: 4.0

## Validação pendente
A correção de fluxo foi aplicada ao código, mas é necessário compilar pelo GitHub Actions e testar no aparelho com o Shizuku iniciado. A injeção de toques também depende da versão do Android e das permissões concedidas pelo Shizuku.

# Formato de perfil (versão 1)

```json
{ "format": "nexus-profile", "version": 1,
  "profile": { "name": "Free Fire", "pkg": "com.dts.freefireth", "vis": true,
    "b": [ { "l":"Atirar", "k":"Mouse Esq", "t":"tap", "x":86, "y":66, "s":56, "v":false,
             "dl": { "act":{"on":false,"ms":0}, "rep":{"on":false,"ms":90}, "hold":{"on":false,"ms":50}, "deb":{"on":false,"ms":0} } },
           { "l":"Vista", "t":"look", "k":"Mouse Mover", "x":72, "y":44, "s":64,
             "vs": { "sx":50, "sy":50, "invY":false, "smooth":0, "accel":0, "gain":1 } } ] } }
```
* `t`: `tap | toggle | turbo | stick | look`. Posições `x`,`y` em % da tela; `s` em px (28–110).
* `dl.*.ms`: inteiros de 0 a 5000 (o limite do usuário é aplicado na interface e pelo nativo via `DelayPolicy.clamp`).
* `vs`: `sx,sy` 1–100; `smooth` 0–90; `accel` 0–100; `gain` 0,1–5; `mode` `click`|`hold` (v5.1; ausente = `click`).
* Backup completo: `{ "format":"nexus-backup", "version":1, "profiles":[…], "settings":{…} }`.
* Importação valida formato, versão e **sanitiza** todos os campos (valores fora do limite são cortados, no máximo 60 controles por perfil).

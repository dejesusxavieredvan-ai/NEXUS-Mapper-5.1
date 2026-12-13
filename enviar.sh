#!/data/data/com.termux/files/usr/bin/bash
# Envia esta versao para o seu repositorio numa branch nova (nexus-v3), SEM apagar a main.
# Rode de dentro da pasta onde voce extraiu o zip:  bash enviar.sh
set -e
pkg install -y git >/dev/null 2>&1 || true
read -p "Usuario do GitHub [dejesusxavieredvan-ai]: " U; U=${U:-dejesusxavieredvan-ai}
read -p "Repositorio [NEXUS-Mapper]: " R; R=${R:-NEXUS-Mapper}
read -s -p "Token (nao aparece enquanto digita): " T; echo
SRC="$(pwd)"; DST="$SRC/../nexus-repo-tmp"
rm -rf "$DST"
git clone "https://$U:$T@github.com/$U/$R.git" "$DST"
cd "$DST"
git config user.name "$U"; git config user.email "$U@users.noreply.github.com"
git checkout -b nexus-v3
cp -a "$SRC"/. "$DST"/
rm -f "$DST/enviar.sh"
git add -A
git commit -m "NEXUS Mapper 3.0: interface completa, editor, Vista X/Y, delay por tecla, perfis, Shizuku, HUD, icone e Actions"
git push -u origin nexus-v3
echo
echo "Enviado na branch nexus-v3. No GitHub: aba Actions > Build APK (branch nexus-v3)."
echo "Quando o APK estiver bom: Pull requests > New > nexus-v3 -> main > Merge."

import json, re, sys
from playwright.sync_api import sync_playwright
MOCK = """
window.__calls=[];window.__map='';
window.Android={
 shizukuState:()=>window.__sz||'ok', shizukuAsk:()=>__calls.push('ask'), shizukuExec:c=>{__calls.push(c);
   if(c==='wm size')return JSON.stringify({ok:true,code:0,out:'Physical size: 720x1600\\n'});
   if(c==='wm density')return JSON.stringify({ok:true,code:0,out:'Physical density: 320\\n'});
   if(c==='cat /proc/stat')return JSON.stringify({ok:true,code:0,out:'cpu  1 2 3 4\\n'});
   if(c.startsWith('cmd game mode'))return JSON.stringify({ok:true,code:0,out:'Game mode: standard\\n'});
   return JSON.stringify({ok:true,code:0,out:'ok'})},
 shizukuLog:()=>JSON.stringify([['10:00:00','wm size','0','Physical size']]), shizukuDisconnect:()=>{}, injectState:()=>'ok',
 overlay:()=>'ok', overlayAsk:()=>{}, notif:()=>'ok', notifAsk:()=>{}, saveMap:j=>{window.__map=j}, getMap:()=>window.__map, mapRev:()=>1,
 running:()=>false, start:p=>{__calls.push('start:'+p);return 'ok'}, stop:()=>{}, hudStart:c=>{__calls.push('hud:'+c);return 'ok'}, hudStop:()=>{}, hudOn:()=>false, refreshRates:()=>'[60,90,120]', freeRam:()=>JSON.stringify({before:1.5e9,after:1.74e9,ok:true,out:''}),
 metrics:()=>JSON.stringify({memT:4e9,memA:1.5e9,temp:36.5,hz:90,cpu:23}),
 device:()=>JSON.stringify({w:720,h:1600,dpi:320,land:false,sdk:36,rel:'16',man:'samsung',model:'SM-A075',kbd:['Teclado BT'],mouse:['Mouse BT']}),
 version:()=>'3.0', share:()=>{}, vibrate:()=>{}, toast:()=>{}
};"""
res=[]
def ok(name,cond,extra=''):
    res.append((name,bool(cond),extra)); print(('OK   ' if cond else 'FALHA'),name,extra)
with sync_playwright() as p:
    b=p.chromium.launch(); ctx=b.new_context(viewport={'width':390,'height':800}); ctx.add_init_script(MOCK)
    pg=ctx.new_page(); errs=[]; pg.on('pageerror',lambda e:errs.append(str(e)))
    pg.goto('file://' + __import__('os').path.abspath('app/src/main/assets/index.html') + ''); pg.wait_for_timeout(700)
    ok('abre sem erro',not errs,str(errs))
    ok('home mostra Shizuku autorizado','conectado' in pg.inner_text('#hsz').lower())
    ok('home detecta teclado e mouse','Teclado BT' in pg.inner_text('#hkb') and 'Mouse BT' in pg.inner_text('#hms'))
    pg.screenshot(path='h1.png')
    # navegação nas 6 seções
    for t in ['edit','prof','perf','dev','set','home']:
        pg.click(f'nav button[data-t="{t}"]'); pg.wait_for_timeout(250)
        ok('seção '+t,pg.is_visible(f'#s-{t}'))
    # editor: tela limpa, adicionar W
    pg.click('nav button[data-t="edit"]'); pg.wait_for_timeout(200)
    ok('tela começa limpa',pg.evaluate("document.querySelectorAll('.kb').length")==0)
    pg.click('#tadd'); pg.click('#mb [data-k="W"]'); pg.click('#tadd'); pg.click('#mb [data-k="Mouse Esq"]'); pg.click('#tadd'); pg.click('#mb [data-k="@look"]')
    ok('3 controles criados',pg.evaluate("document.querySelectorAll('.kb').length")==3)
    ok('indica não salvo','não salvas' in pg.inner_text('#dirty'))
    ok('botão Salvar ativo',pg.is_enabled('#tsave'))
    # X exclui só o selecionado/clicado
    ids=pg.evaluate("[...document.querySelectorAll('.kb')].map(e=>e.dataset.id)")
    pg.click(f'.kb[data-id="{ids[0]}"] .x'); pg.wait_for_timeout(100)
    left=pg.evaluate("[...document.querySelectorAll('.kb')].map(e=>e.dataset.id)")
    ok('X exclui só um controle',left==ids[1:],str(left))
    pg.click('#undo'); ok('desfazer exclusão',pg.evaluate("document.querySelectorAll('.kb').length")==3)
    # salvar persiste
    pg.click('#tsave'); pg.wait_for_timeout(100)
    ok('Salvar limpa indicador','Tudo salvo' in pg.inner_text('#dirty'))
    saved=json.loads(pg.evaluate("localStorage.getItem('nexus3')")); 
    ok('persistiu no armazenamento',len(saved['profiles'][0]['b'])==3)
    nat=json.loads(pg.evaluate("window.__map")); ok('enviou ao nativo',len(nat['b'])==3)
    # engrenagem de uma tecla: delays independentes
    idsN=pg.evaluate("[...document.querySelectorAll('.kb')].map(e=>e.dataset.id)")
    pg.click(f'.kb[data-id="{idsN[0]}"] .g'); pg.wait_for_timeout(150)
    pg.check('#w-act'); pg.fill('#dactn','120'); pg.dispatch_event('#dactn','change')
    ok('slider e número iguais',pg.input_value('#dactr')=='120' and pg.input_value('#dactn')=='120')
    pg.fill('#dactn','0.1'); pg.dispatch_event('#dactn','change')
    ok('decimal rejeitado com explicação','1 ms' in pg.inner_text('#dactt') or pg.input_value('#dactn')=='0',pg.inner_text('#dactt')+' / '+pg.input_value('#dactn'))
    pg.fill('#dactn','9999'); pg.dispatch_event('#dactn','change')
    ok('acima do máximo é limitado',pg.input_value('#dactn')=='1000',pg.inner_text('#dactt'))
    pg.fill('#dactn','150'); pg.dispatch_event('#dactn','change')
    ok('repeat não se aplica a Toque','Só no tipo Turbo' in pg.inner_text('#mb'))
    pg.click('#mb #ok'); pg.wait_for_timeout(100)
    # segunda tecla independente
    pg.click(f'.kb[data-id="{idsN[1]}"] .g'); pg.wait_for_timeout(150)
    ok('delay da outra tecla independente',pg.input_value('#dactn')=='0' and not pg.is_checked('#w-act'))
    pg.click('#mb #ok')
    # Vista: X e Y
    pg.click(f'.kb[data-id="{idsN[2]}"] .g'); pg.wait_for_timeout(150)
    ok('engrenagem da Vista mostra X e Y','horizontal (X)' in pg.inner_text('#mb') and 'vertical (Y)' in pg.inner_text('#mb'))
    pg.fill('#vsxn','80'); pg.dispatch_event('#vsxn','change'); pg.fill('#vsyn','30'); pg.dispatch_event('#vsyn','change')
    pg.check('#vi'); pg.click('#vm'); pg.wait_for_timeout(100); ok('modo da seta começa em Clique e vira Segurar','Segurar' in pg.inner_text('#vm')); pg.click('#mb #ok'); pg.click('#tsave'); pg.wait_for_timeout(100)
    saved=json.loads(pg.evaluate("localStorage.getItem('nexus3')")); lk=[x for x in saved['profiles'][0]['b'] if x['t']=='look'][0]
    ok('Vista salva X/Y/invert no perfil',lk['vs']['sx']==80 and lk['vs']['sy']==30 and lk['vs']['invY'] is True,str(lk['vs']))
    ok('modo Segurar da Vista salvo no perfil',lk['vs'].get('mode')=='hold' and lk['vs']['invY'] is True,str(lk['vs']))
    dl=[x for x in saved['profiles'][0]['b'] if x['t']=='tap'][0]['dl']['act']
    ok('delay salvo no perfil',dl['on'] and dl['ms']==150,str(dl))
    # sensibilidade de câmera não existe fora da Vista
    for t in ['set','perf','dev']:
        pg.click(f'nav button[data-t="{t}"]'); txt=pg.inner_text(f'#s-{t}')
        ok('sem sensibilidade de câmera em '+t,'Sensibilidade horizontal' not in txt)
    # recarrega: restaura layout
    pg.reload(); pg.wait_for_timeout(500); pg.click('nav button[data-t="edit"]'); pg.wait_for_timeout(200)
    ok('layout restaurado após reiniciar',pg.evaluate("document.querySelectorAll('.kb').length")==3)
    # sair com alterações pede confirmação
    pg.click('#tadd'); pg.click('#mb [data-k="Q"]'); pg.click('nav button[data-t="prof"]'); pg.wait_for_timeout(150)
    ok('aviso de alterações não salvas','Alterações não salvas' in pg.inner_text('#mb'))
    pg.click('#mb #a'); pg.click('#trest'); pg.click('#mb #y'); pg.wait_for_timeout(100)
    ok('restaurar salvo descarta alterações',pg.evaluate("document.querySelectorAll('.kb').length")==3)
    # perfis
    pg.click('nav button[data-t="prof"]'); pg.wait_for_timeout(200)
    pg.click('#pn'); pg.fill('#nn','Treino'); pg.click('#mb #y'); pg.wait_for_timeout(100)
    ok('criar perfil',pg.inner_text('#s-prof').count('Treino')>=1)
    pg.click('[data-a="dup"] >> nth=0'); pg.wait_for_timeout(100)
    ok('duplicar perfil','(cópia)' in pg.inner_text('#s-prof'))
    pg.click('[data-a="exp"] >> nth=0'); pg.wait_for_timeout(100)
    exp=pg.input_value('#tx'); o=json.loads(exp); ok('exportar formato nexus-profile',o['format']=='nexus-profile' and len(o['profile']['b'])==3)
    pg.click('#mb #cx')
    pg.click('#pi'); pg.fill('#tx',exp); pg.click('#mb #ok'); pg.wait_for_timeout(100)
    ok('importar perfil',pg.inner_text('#s-prof').count('Free Fire')>=2)
    pg.click('#pi'); pg.fill('#tx','{lixo'); pg.click('#mb #ok'); ok('importar inválido recusado','JSON inválido' in pg.inner_text('#toast')); pg.click('#mb #cx')
    n0=pg.evaluate("JSON.parse(localStorage.getItem('nexus3')).profiles.length")
    pg.click('[data-a="del"] >> nth=1'); pg.click('#mb #y'); pg.wait_for_timeout(100)
    ok('excluir perfil',pg.evaluate("JSON.parse(localStorage.getItem('nexus3')).profiles.length")==n0-1)
    pg.click('[data-a="play"] >> nth=0'); pg.wait_for_timeout(100)
    ok('jogar chama o nativo com o pacote',pg.evaluate("__calls.some(c=>c.startsWith('start:com.dts'))"))
    # desempenho
    pg.click('nav button[data-t="perf"]'); pg.wait_for_timeout(300)
    t=pg.inner_text('#s-perf'); ok('métricas reais exibidas','23%' in t and '36.5' in t and '90 Hz' in t)
    pg.click('#hon'); ok('HUD pede ao nativo',pg.evaluate("__calls.some(c=>c.startsWith('hud:'))"))
    # otimização real
    pg.click('nav button[data-t="perf"]'); pg.wait_for_timeout(300)
    pg.evaluate("__calls.length=0"); pg.click('[data-pm="max"]'); pg.wait_for_timeout(150)
    c=pg.evaluate("__calls"); r=pg.inner_text('#pres')
    ok('FPS MAX: modo de jogo performance',any(x.startswith('cmd game set --mode performance com.dts') for x in c),str(c))
    ok('FPS MAX: trava no maior Hz suportado','settings put system min_refresh_rate 120' in c and 'settings put system peak_refresh_rate 120' in c)
    ok('FPS MAX: resultado ✔ exibido','✔' in r)
    pg.evaluate("__calls.length=0"); pg.click('[data-pm="bal"]'); pg.wait_for_timeout(100)
    ok('Equilibrado: volta ao automático','settings delete system min_refresh_rate' in pg.evaluate("__calls"))
    pg.evaluate("__calls.length=0"); pg.click('[data-hz="90"]'); pg.wait_for_timeout(100)
    ok('Limite de taxa: 90 Hz aplicado','settings put system peak_refresh_rate 90' in pg.evaluate("__calls"))
    pg.click('#pram'); pg.wait_for_timeout(300)
    ok('Limpar RAM mostra números medidos','1500 MB' in pg.inner_text('#pres') or '1431 MB' in pg.inner_text('#pres'),pg.inner_text('#pres'))
    pg.evaluate("window.__sz='needperm'"); pg.evaluate("__calls.length=0"); pg.click('[data-pm="eco"]'); pg.wait_for_timeout(100)
    ok('sem Shizuku autorizado nada é executado',not pg.evaluate("__calls.some(c=>c.startsWith('settings')||c.startsWith('cmd game set'))")); pg.evaluate("window.__sz='ok'")
    # dispositivo
    pg.click('nav button[data-t="dev"]'); pg.wait_for_timeout(400)
    t=pg.inner_text('#s-dev'); ok('capacidades listadas','Injeção de toques' in t and 'Disponível' in t)
    ok('log de operações','wm size' in t)
    ok('gráficos via shizuku','Resolução' in t and '720' in t)
    pg.screenshot(path='d1.png')
    # estados do shizuku
    for st in ['notinstalled','notstarted','needperm','denied','unavailable']:
        pg.evaluate(f"window.__sz='{st}'"); pg.click('nav button[data-t="home"]'); pg.wait_for_timeout(250)
        ok('estado '+st+' exibido',{'notinstalled':'Não instalado','notstarted':'Não iniciado','needperm':'Aguardando','denied':'negada','unavailable':'Indisponível'}[st] in pg.inner_text('#hsz'))
    pg.evaluate("window.__sz='ok'")
    # config
    pg.click('nav button[data-t="set"]'); pg.wait_for_timeout(200)
    pg.select_option('#th','img'); pg.wait_for_timeout(200); ok('tema com imagens','img' in pg.evaluate("document.body.className"))
    pg.screenshot(path='s1.png')
    print('erros de página:',errs)
    b.close()
bad=[r for r in res if not r[1]]; print('TOTAL',len(res),'FALHAS',len(bad)); 
sys.exit(1 if bad or errs else 0)

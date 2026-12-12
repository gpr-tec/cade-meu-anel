"""Behavior checks for the standalone Portuguese demo. No live data or external page."""
from pathlib import Path
from playwright.sync_api import sync_playwright, expect
ROOT = Path(__file__).resolve().parents[1]
with sync_playwright() as pw:
    browser = pw.chromium.launch()
    page = browser.new_page(viewport={"width":1120,"height":920}, timezone_id="America/Sao_Paulo", reduced_motion="reduce")
    errors=[]
    page.on('pageerror',lambda error:errors.append(str(error)))
    page.set_default_timeout(2500)
    page.goto((ROOT/'prototype.html').as_uri())
    def tap(action,root="main"):
        page.locator(f'{root} [data-do="{action}"]').click()
    def setfield(name,value,root="dialog"):
        el=page.locator(f'{root} [name="{name}"]')
        if el.evaluate("e=>e.tagName")=="SELECT": el.select_option(value)
        else: el.fill(value)
    def save():
        page.locator('dialog .action').click()
    def check(*expected,root="main"):
        for item in expected:
            expect(page.locator(root)).to_contain_text(item,timeout=1400)
    def scene(n):
        tap('scene'+str(n),'aside')
    def tab(n):tap('tab'+str(n),'nav')
    def layout():
        assert page.evaluate('''()=>[document.documentElement,document.querySelector("main"),...document.querySelectorAll("dialog[open],nav:not([hidden])")].every(e=>e.scrollWidth<=e.clientWidth+1)''')
    check('13','8 de 21 dias','9 de junho às 20:00')
    page.screenshot(path=ROOT/'preview.png')
    # Reading the leaflet must preserve both a draft and the confirmed reminder.
    scene(6);setfield('phase','break','main');setfield('mode','custom','main')
    setfield('pause','5','main');tap('tips')
    check('Uma pausa de 5 dias?', 'não define uma pausa de 5 dias a cada ciclo',root='dialog')
    page.evaluate("window.open = url => {window.openedSource=url}")
    for n in [14,12]:
        tap('bula'+str(n),'dialog')
        assert page.evaluate('window.openedSource') == f'https://www.organon.com/brazil/wp-content/uploads/sites/33/2023/06/nuvaring_bula_paciente.pdf#page={n}'
    tap('close','dialog')
    expect(page.locator('#setup [name=pause]')).to_have_value('5')
    page.locator('#setup .action').click();save();check('1 de junho às 12:00')
    before=page.evaluate('JSON.stringify([state,undo,alerts()])')
    tap('tips');page.keyboard.press('Escape');check('1 de junho às 12:00')
    tab(2);setfield('pause','4','main');tap('tips');tap('close','dialog')
    expect(page.locator('#prefs [name=pause]')).to_have_value('4')
    assert page.evaluate('JSON.stringify([state,undo,alerts()])')==before
    scene(0)
    tab(1);tap("next")
    page.get_by_label("9 de junho",exact=True).click()
    check('Retirada prevista às 20:00')
    page.get_by_label("16 de junho",exact=True).click()
    check('Inserção prevista')
    scene(1);tap('record');setfield('time','18:01');save()
    check('ainda não chegou',root='dialog')
    tap('close','dialog');check('Retirada prevista')
    scene(2);tap('record');setfield('actual','2026-05-25');setfield('time','20:00');save()
    check('1 de junho às 20:00','Pausa');tap('undo')
    tap('record');setfield('pause','4');save();check('31 de maio às 12:00','Personalizado')
    tap('undo');tap('record');save();check('3 de junho às 12:00')
    scene(5);check('mais de 7 dias');tap('snooze');check('12:30',root='dialog');tap('close','dialog')
    tap('record');save();check('Pausa registrada acima de 7 dias','17 de junho às 12:00')
    tab(0);tap('edit');setfield('at','10:00');save()
    tab(1);tap('history');tap('edit0','dialog');setfield('out','2026-05-27');setfield('outAt','11:00');save()
    check('sobrepor',root='dialog')
    setfield('outAt','12:01');save()
    check('ainda não chegou',root='dialog');tap('close','dialog')
    scene(0);tap('incident');setfield('duration','3 horas');check('não esclarece',root='dialog');save()
    check('Registrar retorno','Retorno ou troca');tap('incident');setfield('duration','Mais de 3 horas');save()
    check('Retorno do mesmo anel','9 de junho às 20:00')
    tap('replace');save();check('17 de junho às 12:00')
    tab(2);expect(page.locator('[name=count]')).to_have_value('2')
    tab(0);tap('undo');check('9 de junho às 20:00')
    tap('diary2');setfield('value','Teste <script> & privacidade');save()
    tab(1);check('Teste <script> & privacidade')
    tap('diary0');page.get_by_text('Calma',exact=True).click();save()
    tap('diary1');page.get_by_text('Leve',exact=True).click();save()
    tab(0);check('Calma','Leve')
    tab(2);setfield('mode','custom','main');setfield('wear','10','main');setfield('every','2','main')
    page.locator('#prefs .action').click();check('29 de maio',root='dialog');save()
    check('8 de 10 dias');tap('record');check('Sem pausa',root='dialog');save()
    check('Sem pausa');tap('record');save();check('6 de junho','Calma')
    tab(1);tap('history');tap('edit0','dialog')
    setfield('outAt','12:00');setfield('start','2026-05-21');save()
    check('Calma')
    for phase,expected in [('break','3 de junho'),('plan','Primeira inserção'),('in','17 de junho')]:
        scene(6);setfield('phase',phase,'main');page.locator('#setup .action').click();save();check(expected)
    scene(6);setfield('date','2026-04-29','main');page.locator('#setup .action').click();save()
    expect(page.locator('main')).not_to_contain_text('mais de 4 semanas')
    tap('edit');setfield('at','11:59');save();check('mais de 4 semanas')
    scene(6);setfield('phase','break','main');setfield('date','2026-05-20','main');page.locator('#setup .action').click();save()
    check('Inserção agora')
    expect(page.locator('main')).not_to_contain_text('mais de 7 dias')
    tap('edit');setfield('outAt','11:59');save();check('mais de 7 dias')
    scene(6);setfield('date','2026-04-28','main');page.locator('#setup .action').click();save()
    check('mais de 4 semanas');tap('record');save();check('Uso registrado acima de 4 semanas')
    scene(6);setfield('date','2026-05-11','main');page.locator('#setup .action').click();save()
    tap('incident');setfield('duration','Mais de 3 horas');check('3ª semana','7 dias anteriores',root='dialog');tap('close','dialog')
    for width,height in [(390,844),(320,640)]:
        page.set_viewport_size({'width':width,'height':height})
        assert page.evaluate('[innerWidth,innerHeight]')==[width,height]
        for n in range(7):
            tap('scenes','#app');tap('scene'+str(n),'dialog');layout()
            tap('tips');layout();tap('close','dialog')
            if n!=6:
                tap('record');layout();tap('close','dialog')
                tab(1);layout();tab(2);layout();tab(0)
    # No transition should delay a save, a back action, or dismissal.
    tap('tips');assert page.evaluate('document.getAnimations().length')==0;tap('close','dialog')
    page.emulate_media(reduced_motion='no-preference')
    assert page.evaluate('moves()')
    tap('scenes','#app');tap('scene2','dialog')
    tap('record');save()
    check('Retirada registrada',root='nav')
    assert page.evaluate('document.getAnimations().length')>0
    page.emulate_media(reduced_motion='reduce')
    assert page.evaluate('''async () => {
        for(let i=0; i<6; i++) {
            await new Promise(requestAnimationFrame)
            if(!moves() && !document.getAnimations().length) return true
        }
        return false
    }''')
    tap('undo');check('Retirada pendente')
    assert not errors,errors
    print('PASS · setup, due/late, corrections, calendar, interruption, custom, inventory, diary, undo and mobile layouts')
    browser.close()

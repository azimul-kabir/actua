"""Takes pictures of the demo budget for promo images on an emulator. Temporary; never merged."""
import glob, html, json, os, re, subprocess, sys, time, traceback

PKG = 'com.azimulkabir.actua.debug'
PART = sys.argv[1]
os.makedirs('out', exist_ok=True)

def sh(c): return subprocess.run(['adb', 'shell', c], capture_output=True, text=True).stdout

def dump():
    x = ''
    for _ in range(4):
        sh('uiautomator dump /sdcard/u.xml'); x = sh('cat /sdcard/u.xml')
        if '<node' in x: break
        time.sleep(1)
    return x

def nodes(x=None):
    r = []
    for m in re.finditer(r'<node [^>]*>', x or dump()):
        a = dict(re.findall(r'([\w-]+)="([^"]*)"', m[0])); b = list(map(int, re.findall(r'\d+', a['bounds'])))
        if b[3] > b[1] and b[2] > b[0]:
            r.append((html.unescape(a.get('text', '')), html.unescape(a.get('content-desc', '')), b, a.get('clickable') == 'true'))
    return r

def shot(n):
    time.sleep(1.2)
    open(f'out/{n}.png', 'wb').write(subprocess.run(['adb', 'exec-out', 'screencap', '-p'], capture_output=True).stdout)
    open(f'out/{n}.xml', 'w').write(dump()); print('shot', n, flush=True)

def tap_at(b, wait=1.5): sh(f'input tap {(b[0]+b[2])//2} {(b[1]+b[3])//2}'); time.sleep(wait)
def has(t, exact=True): return any((t in n[:2]) if exact else any(t in s for s in n[:2]) for n in nodes())

def tap(t, exact=True, last=False, tries=5, scroll=False):
    for _ in range(tries):
        c = [n for n in nodes() if any((s == t) if exact else (t in s) for s in n[:2])]
        if c: tap_at((c[-1] if last else c[0])[2]); print('tap', t, flush=True); return True
        if scroll: swipe()
        else: time.sleep(1)
    print('MISSING', t, flush=True); t == 'Close app' or shot('missing-' + re.sub(r'\W', '', t)); return False

SIZE = [1080, 2400]
def swipe(a=.72, b=.36): sh(f'input swipe {SIZE[0]//2} {int(SIZE[1]*a)} {SIZE[0]//2} {int(SIZE[1]*b)} 900'); time.sleep(1.2)
def back(): sh('input keyevent 4'); time.sleep(1.2)
def start(): sh(f'am force-stop {PKG}'); time.sleep(.7); sh(f'am start -W -n {PKG}/com.azimulkabir.actua.MainActivity'); time.sleep(5)
def widget(a): sh(f'am start -W -n {PKG}/com.azimulkabir.actua.MainActivity -a com.azimulkabir.actua.widget.{a}'); time.sleep(4)

def step(f):
    print('==', f.__name__, flush=True)
    try: f()
    except Exception: traceback.print_exc()

def write_prefs(file, kv):
    p = f'shared_prefs/{file}.xml'; x = sh(f'run-as {PKG} cat {p}')
    if '<map' not in x: x = "<?xml version='1.0' encoding='utf-8' standalone='yes' ?>\n<map>\n</map>"
    x = x.replace('<map />', '<map>\n</map>')
    for k, v in kv.items():
        x = re.sub(rf'\s*<(string|boolean|int|long) name="{re.escape(k)}".*?(/>|</string>)', '', x)
        e = f'<boolean name="{k}" value="{str(v).lower()}" />' if isinstance(v, bool) else f'<int name="{k}" value="{v}" />' if isinstance(v, int) else f'<string name="{k}">{html.escape(v)}</string>'
        x = x.replace('</map>', f'    {e}\n</map>')
    subprocess.run(['adb', 'shell', f"run-as {PKG} sh -c 'mkdir -p shared_prefs; cat > {p}'"], input=x, text=True)

def prefs(**kv):
    sh(f'am force-stop {PKG}'); time.sleep(1); write_prefs('display_preferences', {'design_style': 'expressive', 'currency_code@demo': 'USD', **kv}); start()

ALL = ['HOME', 'BUDGET', 'ACCOUNTS', 'TRANSACTIONS', 'REPORTS', 'MANAGE', 'ADD', 'BILLS']
def tabs(*hidden):
    q = lambda l: '[' + ','.join(f'"{i}"' for i in l) + ']'
    sh(f'am force-stop {PKG}'); write_prefs('tab_bar_preferences', {'layout': f'{{"version":1,"order":{q(ALL)},"hidden":{q(hidden)}}}'})

def tab(t): tap(t, last=True); time.sleep(2.5)

def screen(w, h, d):
    SIZE[:] = [w, h]; sh(f'wm size {w}x{h}'); sh(f'wm density {d}'); time.sleep(3)

def setup():
    subprocess.run(['adb', 'wait-for-device'])
    sh('settings put global hide_error_dialogs 1'); sh('cmd uimode night ' + ('yes' if PART.endswith('dark') else 'no'))
    sh('cmd overlay enable com.android.internal.systemui.navbar.gestural')
    screen(1080, 2400, 420)
    subprocess.run(['adb', 'root']); time.sleep(5); subprocess.run(['adb', 'wait-for-device'])
    sh('settings put global auto_time 0'); sh('settings put system time_12_24 12'); print(sh('date 012510002027'), sh('date'))
    print(subprocess.run(['adb', 'install', '-r', '-g', glob.glob('apk/**/*.apk', recursive=True)[0]], capture_output=True, text=True).stdout)
    sh('settings put global sysui_demo_allowed 1')
    for a in ['enter', 'clock -e hhmm 0941', 'battery -e level 100 -e plugged false', 'network -e wifi show -e level 4 -e fully true', 'network -e mobile hide', 'notifications -e visible false']:
        sh('am broadcast -a com.android.systemui.demo -e command ' + a)
    prefs(); time.sleep(6)

def onboarding():
    for _ in range(4):
        if not tap('Close app', tries=1) and has('Continue'): break
        time.sleep(3)
    prefs()
    shot('welcome'); tap('Continue'); shot('get-started'); tap('Try the demo'); time.sleep(12); shot('first-budget')

def add_and_menu():
    fab = [n for n in nodes() if n[3] and n[2][0] > SIZE[0] * .7 and n[2][1] > SIZE[1] * .78]
    fab = [n for n in fab if n[2][3] - n[2][1] > 120 and n[2][2] - n[2][0] < 200]
    print('fab', fab); tap_at(fab[-1][2] if fab else [890, 2160, 1040, 2310], 2)


BASE = dict(catppuccin_enabled=False, app_theme='Actua', app_font='system', header_art='plain', accent='Violet')
def supporter(on):
    sh(f'am force-stop {PKG}'); time.sleep(1); write_prefs('supporter_perks', {'is_supporter': on})
def look(**kv): prefs(**{**BASE, **kv})

def themes():
    for t in ['PureBlack', 'Catppuccin', 'Nord', 'Gruvbox', 'Solarized', 'RosePine']:
        look(app_theme=t, catppuccin_enabled=t == 'Catppuccin')
        tab('Home'); shot('theme-' + t.lower() + '-home'); tab('Budget'); shot('theme-' + t.lower() + '-budget')
    for f in ['rounded', 'serif', 'clear_digits']: look(app_font=f); tab('Home'); shot('font-' + f); tab('Budget'); shot('font-' + f + '-budget')
    for a in ['waves', 'dots', 'circles', 'gradient']: look(header_art=a); tab('Home'); shot('card-' + a)

def look_json(i, name, **kv):
    return {'id': str(i), 'name': name, 'theme': 'Actua', 'accent': 'Violet', 'font': 'system', 'appIcon': 'Default', 'widgetStyle': 'Default', 'widgetRadius': 'System', 'widgetOpacity': 100, 'homeCard': 'plain', **kv}

def page(name, item, n=1, **kv):
    look(**kv); tab('Manage')
    if tap('Appearance', scroll=True, tries=7) and tap(item, scroll=True, tries=9):
        time.sleep(2); shot(name)
        for i in range(2, n + 1): swipe(); shot(f'{name}-{i}')

def pages():
    looks = json.dumps([look_json(1, 'Evening', theme='RosePine', font='serif', appIcon='Midnight', widgetStyle='GradientAccent', homeCard='waves'),
        look_json(2, 'Forest', accent='Forest', appIcon='Forest', font='rounded', homeCard='dots', widgetStyle='AccentTinted'), look_json(3, 'Winter', theme='Nord', appIcon='Winter', widgetStyle='SolidDark')])
    prefs(saved_looks=looks)
    page('page-saved-looks', 'Saved looks', 2)
    if tap('Apply', tries=2): time.sleep(2); shot('page-saved-looks-applied'); start(); tab('Home'); shot('saved-look-home')
    page('page-accent', 'Accent color', 4); page('page-font', 'Font'); page('page-home-card', 'Home card background', 2, header_art='waves')
    page('page-badge', 'Badge design'); page('page-app-icon', 'App icon', 2)
    look(); tab('Manage'); tap('Appearance', scroll=True, tries=7); swipe(); swipe(); shot('page-extras'); swipe(); shot('page-extras-2'); swipe(); shot('page-extras-3')

def icon_color():
    look(show_category_icons=True); tab('Budget')
    for cat, icon, color in (('Groceries', 'shopping-cart', 'Green'), ('Transport', 'car', 'Blue')):
        start(); tab('Budget')
        b = find(cat)
        if not b: continue
        x, y = (b[0]+b[2])//2, (b[1]+b[3])//2; sh(f'input swipe {x} {y} {x} {y} 900'); time.sleep(2)
        if not tap('Category icon'): continue
        tap('Lucide'); time.sleep(1); tap(color); time.sleep(1); shot('icon-color-' + cat.lower())
        print([n[:2] for n in nodes()][:60])
        tap(icon, exact=False, tries=2); time.sleep(1); start()
    tab('Budget'); shot('icon-color-budget')

def launcher():
    page('page-app-icon-winter', 'App icon'); tap('Winter', scroll=True); time.sleep(1); shot('page-app-icon-winter-chosen')
    sh('input keyevent 3'); time.sleep(8); sh('input swipe 540 1900 540 500 300'); time.sleep(3); shot('launcher-winter')

def trial():
    supporter(False); page('locked-accent', 'Accent color', 1)
    for _ in range(6):
        t = [n for n in nodes() if 'Nord' in n[1] and 'Try' in n[1] and n[2][3] < SIZE[1] * .85]
        if t: break
        swipe()
    if t: tap_at(t[0][2], 3)
    shot('trial-accent'); start(); tab('Home'); shot('trial-home'); tab('Budget'); shot('trial-budget')
    page('locked-font', 'Font'); page('locked-home-card', 'Home card background'); page('locked-badge', 'Badge design'); page('locked-saved-looks', 'Saved looks')

def celebrate():
    for s in ('window_animation_scale', 'transition_animation_scale', 'animator_duration_scale'): sh(f'settings put global {s} 1')
    look(celebrations=True); tab('Manage'); tap('Appearance', scroll=True, tries=7); tap('Effect', scroll=True, tries=9); time.sleep(1); shot('page-celebrations')
    for e in ('Fireworks', 'Coins', 'Confetti'):
        b = find(e)
        if not b: tap('Effect', tries=2); b = find(e)
        if not b: continue
        p = subprocess.Popen(['adb', 'shell', f'screenrecord --time-limit 6 /sdcard/{e}.mp4']); time.sleep(1.5); quick(b, 0); p.wait(); time.sleep(1)
        subprocess.run(['adb', 'pull', f'/sdcard/{e}.mp4', f'out/celebrate-{e.lower()}.mp4'])
        if not find(e): tap('Effect', tries=2)

def find(t, exact=True):
    c = [n for n in nodes() if any((s == t) if exact else (t in s) for s in n[:2])]
    if not c: print('MISSING', t, flush=True); shot('missing-' + re.sub(r'\W', '', t))
    return c[0][2] if c else None

def quick(b, wait=2.5): sh(f'input tap {(b[0]+b[2])//2} {(b[1]+b[3])//2}'); time.sleep(wait)



def favorites():
    for t, names in (('Budget', ['Groceries', 'Transport']), ('Accounts', ['Everyday Checking', 'Emergency Savings'])):
        for n in names:
            start(); tab(t)
            if not tap(n, tries=3): continue
            time.sleep(1.5)
            if not tap('avorite', exact=False, tries=1):
                m = [k for k in nodes() if k[3] and k[2][0] > SIZE[0] * .85 and k[2][3] < SIZE[1] * .15]
                if m: tap_at(m[-1][2]); tap('avorite', exact=False, tries=2)

def core():
    tab('Home'); shot('home'); swipe(); shot('home-2'); swipe(); shot('home-3')
    start(); tab('Budget'); shot('budget'); swipe(); shot('budget-2')
    start(); tab('Accounts'); shot('accounts'); tap('Everyday Checking', tries=2); time.sleep(2); shot('account')

def insights():
    prefs(reports_show_insights=True); tab('Reports'); time.sleep(3); shot('insights')
    tap('Spending', tries=2); time.sleep(2); shot('insights-spending')
    tap('Income', tries=2); time.sleep(2); shot('insights-income')
    tap('Overview', tries=2); (tap('Previous month', tries=2) or tap('Previous period', tries=1)); time.sleep(2); shot('insights-earlier')
    tap('Choose period', exact=False, tries=2); time.sleep(2); shot('insights-picker')
    prefs(reports_show_insights=False); tab('Reports'); time.sleep(3); shot('reports')

def search():
    write_prefs('recent_global_searches', {}); sh(f'am force-stop {PKG}')
    write_prefs('recent_global_searches', {'demo': json.dumps(['coffee december', 'fresh market', 'rent', 'display size'])}); start()
    widget('SEARCH'); time.sleep(1); shot('search-keyboard'); sh('input keyevent 4'); time.sleep(1); shot('search-recent')
    for q, n in (('groc', 'categories'), ('market 12', 'words'), ('display', 'settings'), ('credit', 'credit')):
        start(); sh(f'am force-stop {PKG}'); widget('SEARCH'); sh('input text ' + q.replace(' ', '%s')); time.sleep(3); sh('input keyevent 4'); shot('search-' + n)

def transactions():
    tabs('ADD', 'BILLS', 'HOME'); start(); tab('Transactions'); shot('transactions'); swipe(); shot('transactions-2')

def history():
    """Deletes and edits a few demo transactions so History has something to show."""
    for name in ('Slice House', 'Fresh Market', 'Sakura Sushi'):
        start(); tab('Transactions')
        for _ in range(5):
            c = [n for n in nodes() if n[0] == name and n[2][3] < SIZE[1] * .82]
            if c: break
            swipe()
        if not c: print('MISSING row', name); continue
        b = c[0][2]; x, y = (b[0]+b[2])//2, (b[1]+b[3])//2
        sh(f'input swipe {x} {y} {x} {y} 900'); time.sleep(2); shot('selected-' + name.split()[0].lower())
        tap('More actions', tries=2); shot('selection-menu')
        if not tap('Delete', tries=1, exact=False): continue
        time.sleep(1.5); c = [n for n in nodes() if n[0] in ('Delete', 'Delete transaction')]
        if c: shot('delete-question'); tap_at(c[-1][2], 2)
    start(); tab('Manage')
    if tap('History', scroll=True, tries=7): time.sleep(3); shot('history')

def manage():
    tabs('ADD', 'BILLS', 'TRANSACTIONS'); start(); tab('Manage'); shot('manage')
    if tap('Appearance', scroll=True, tries=7): time.sleep(2); shot('appearance'); tap('Display size', scroll=True, tries=6); time.sleep(1); shot('display-size')
    start(); tab('Manage')
    if tap('Dates & schedules', scroll=True, tries=7) or tap('Dates & Schedules', scroll=True, tries=3): time.sleep(2); shot('dates')
    start(); tab('Home'); tap('Customize Home', tries=2); time.sleep(2); shot('customize-home')

def adding():
    start(); tab('Budget'); add_and_menu(); shot('add-menu')
    if tap('Expense', tries=2): time.sleep(2); shot('add-transaction')

setup(); step(onboarding)
if PART in ('themes', 'extras'): supporter(True)
tabs('ADD', 'BILLS', 'TRANSACTIONS'); prefs()
if PART == 'themes': step(themes)
elif PART == 'extras': step(pages); step(launcher)
elif PART == 'dark': [step(f) for f in (favorites, core, insights, search)]
elif PART == 'main': [step(f) for f in (favorites, core, insights, search)]
elif PART == 'more': [step(f) for f in (adding, manage, transactions, history)]

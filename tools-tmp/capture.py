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


def prefs_base(**kv): prefs(**{'accent': 'Violet', 'app_theme': 'Actua', 'reports_show_insights': False, 'budget_view': 'Table', **kv})
def supporter(on):
    sh(f'am force-stop {PKG}'); time.sleep(1); write_prefs('supporter_perks', {'is_supporter': on})

def tops():
    tab('Home'); shot('home')
    start(); tab('Budget'); shot('budget-table')
    start(); tab('Accounts'); shot('accounts')
    for n, f in (('Everyday Credit Card', 'credit-card'), ('Car Loan', 'loan')):
        start(); tab('Accounts')
        if tap(n, scroll=True): time.sleep(2); shot(f); swipe(.7, .45); shot(f + '-2')
    prefs_base(budget_view='Plan'); tab('Budget'); shot('budget'); prefs_base()

def budget_extras():
    prefs_base(budget_view='Table'); tab('Budget')
    for name, dx in (('Groceries', 420), ('Transport', -420)):
        b = find(name)
        if not b: continue
        y = (b[1]+b[3])//2; x = 300 if dx > 0 else 800
        sh(f'input motionevent DOWN {x} {y}')
        for i in range(1, 8): sh(f'input motionevent MOVE {x + dx*i//7} {y}')
        shot('budget-swipe-' + ('right' if dx > 0 else 'left')); sh(f'input motionevent CANCEL {x} {y}'); start(); tab('Budget')
    b = find('Groceries')
    if b:
        x, y = (b[0]+b[2])//2, (b[1]+b[3])//2; sh(f'input swipe {x} {y} {x} {y} 900'); time.sleep(2); shot('category-menu')
        if tap('Category icon'): time.sleep(1); shot('category-icon'); tap('Lucide'); time.sleep(1); shot('category-icon-lucide')
    prefs_base(accent='Teal'); tab('Budget'); shot('budget-accent'); prefs_base()

def reports():
    prefs_base(); tab('Reports'); time.sleep(3); shot('reports-1')
    for i in range(2, 8): swipe(.75, .45); shot(f'reports-{i}')
    prefs_base(reports_show_insights=True); tab('Reports'); time.sleep(3); shot('insights')
    for t in ('Spending', 'Net worth', 'Trends'):
        if tap(t, tries=2): time.sleep(2); shot('insights-' + t.lower().replace(' ', '-'))
    prefs_base()

def adding():
    start(); tab('Budget'); add_and_menu(); shot('add-menu')
    if not tap('Expense', tries=2): return
    time.sleep(2)
    for k in '4250': tap(k, tries=2)
    shot('add-transaction')
    if tap('Foreign currency', tries=2):
        time.sleep(1); shot('foreign-dialog')
        e = [n for n in nodes() if 'urrency code' in n[0] or 'For example EUR' in n[0]]
        if e: tap_at(e[0][2]); sh('input text EUR')
        r = [n for n in nodes() if n[0].startswith('Rate')]
        if r: tap_at(r[0][2]); sh('input text 1.08')
        time.sleep(1); shot('foreign-filled')
        for t in ('Apply', 'Done', 'OK', 'Save', 'Use'):
            if has(t): tap(t, tries=1, last=True); break
        time.sleep(1); shot('foreign-currency')

def splitting():
    start(); tab('Budget'); add_and_menu()
    if not tap('Expense', tries=2): return
    time.sleep(2)
    for k in '4590': tap(k, tries=2)
    tap('Split into multiple categories'); time.sleep(2); shot('split'); print([n[:2] for n in nodes()])
    if not has('By percentage'): tap('Add split', exact=False, tries=1)
    if tap('By percentage', scroll=True, tries=5):
        time.sleep(1); shot('split-dialog'); e = [n for n in nodes() if n[3] and n[2][2]-n[2][0] > 120]; print(e)

def transactions():
    tabs('ADD', 'BILLS', 'HOME'); start(); tab('Transactions'); shot('transactions'); swipe(.7, .5); shot('transactions-2')

def history():
    for name in ('Slice House', 'Fresh Market', 'Sakura Sushi'):
        start(); tab('Transactions')
        for _ in range(5):
            c = [n for n in nodes() if n[0] == name and n[2][3] < SIZE[1] * .82]
            if c: break
            swipe()
        if not c: continue
        b = c[0][2]; x, y = (b[0]+b[2])//2, (b[1]+b[3])//2
        sh(f'input swipe {x} {y} {x} {y} 900'); time.sleep(2); tap('More actions', tries=2)
        if not tap('Delete', tries=1, exact=False): continue
        time.sleep(1.5); c = [n for n in nodes() if n[0] in ('Delete', 'Delete transaction')]
        if c: tap_at(c[-1][2], 2)
    start(); tab('Manage')
    if tap('History', scroll=True, tries=7): time.sleep(3); shot('history')

def search():
    sh(f'am force-stop {PKG}'); widget('SEARCH'); sh('input text credit'); time.sleep(3); sh('input keyevent 4'); shot('search')

def manage():
    for t, f in (('Bills & Calendar', 'bills-calendar'), ('Scheduled Transactions', 'schedules'), ('Rules', 'rules')):
        start(); tab('Manage')
        if tap(t, scroll=True, tries=7): time.sleep(3); shot(f); swipe(.7, .5); shot(f + '-2')

def appearance():
    supporter(True); prefs_base()
    for t, f, n in (('Accent color', 'accent', 4), ('App icon', 'app-icon', 2), ('Widget style', 'widget-styles', 2), ('Saved looks', 'looks', 1)):
        start(); tab('Manage')
        if tap('Appearance', scroll=True, tries=7) and tap(t, scroll=True, tries=9):
            time.sleep(2); shot(f)
            for i in range(2, n + 1): swipe(); shot(f'{f}-{i}')
    for th in ('PureBlack', 'Nord', 'Gruvbox', 'RosePine'):
        prefs_base(app_theme=th); tab('Home'); shot('theme-' + th.lower())
    prefs_base(accent='Custom', custom_accent_color=-13730453); start(); tab('Manage')
    if tap('Appearance', scroll=True, tries=7) and tap('Accent color', scroll=True, tries=9): time.sleep(2); swipe(); shot('custom-accent')
    prefs_base(accent='Violet', catppuccin_enabled=True, app_theme='Catppuccin'); start(); tab('Manage')
    if tap('Appearance', scroll=True, tries=7) and tap('Accent color', scroll=True, tries=9): time.sleep(2); swipe(); shot('catppuccin'); swipe(); shot('catppuccin-2')

def second():
    start(); tab('Budget'); add_and_menu()
    if tap('Expense', tries=2):
        time.sleep(2)
        for k in '4590': tap(k, tries=2)
        tap('Done'); time.sleep(1); tap('Split into multiple categories', scroll=True, tries=3); time.sleep(2); shot('split')
        if tap('By percentage', scroll=True, tries=5):
            time.sleep(1); x = dump(); e = re.findall(r'class="android.widget.EditText"[^>]*bounds="([^"]*)"', x)
            for b, v in zip(e, ('70', '30')):
                tap_at(list(map(int, re.findall(r'\d+', b))), 1); sh('input keyevent --longpress 67 67 67 67'); sh('input text ' + v)
            sh('input keyevent 4') if 'mInputShown=true' in sh('dumpsys input_method') else None
            time.sleep(1); shot('split-percent')
    start(); tab('Manage')
    if tap('Bills & Calendar', scroll=True, tries=7): time.sleep(2); tap('Next month', exact=False, tries=2); time.sleep(2); shot('bills-calendar')
    prefs_base(color_budgeted_amounts=True); tab('Budget'); shot('budget-accent'); prefs_base(color_budgeted_amounts=False, show_category_icons=True)
    for cat, e in (('Groceries', 'shopping-cart'), ('Utilities', 'lightbulb')):
        start(); tab('Budget'); b = find(cat)
        if not b: continue
        x, y = (b[0]+b[2])//2, (b[1]+b[3])//2; sh(f'input swipe {x} {y} {x} {y} 900'); time.sleep(2)
        sh('input swipe 540 2100 540 900 600'); time.sleep(1.5)
        if tap('Category icon'): time.sleep(1.5); shot('category-icons'); tap('Lucide'); time.sleep(1); shot('category-icons-lucide'); break
    prefs_base(show_category_icons=False); tab('Reports'); time.sleep(2)
    for _ in range(8):
        c = [n for n in nodes() if n[0] == 'Show breakdown' and n[2][3] < SIZE[1] * .85]
        if c: tap_at(c[0][2], 2); break
        swipe(.7, .45)
    b = find('Spending by category')
    if b: sh(f'input swipe 540 {b[1]} 540 560 1500'); time.sleep(1.5)
    shot('reports')

setup(); step(onboarding); tabs('ADD', 'BILLS', 'TRANSACTIONS'); prefs_base()
P = PART.split('-')[0]
if P == 'a': [step(f) for f in (favorites, tops, budget_extras)]
if P == 'b': [step(f) for f in (reports, adding, splitting, search, manage, transactions, history)]
if P == 'd': step(second)
if P == 'c': step(appearance)

"""Takes pictures of the demo budget in the Expressive design on an emulator. Temporary; never merged."""
import glob, html, os, re, subprocess, sys, time, traceback

PKG = 'com.azimulkabir.actua.debug'
PART, FONT = sys.argv[1].split('-')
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
    open(f'out/{n}.txt', 'w').write(sh(f'run-as {PKG} cat files/text-check.txt')); print('shot', n, flush=True)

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
def start(): sh(f'am start -W -n {PKG}/com.azimulkabir.actua.MainActivity'); time.sleep(5)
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
        x = re.sub(rf'\s*<(string|boolean) name="{re.escape(k)}".*?(/>|</string>)', '', x)
        e = f'<boolean name="{k}" value="{str(v).lower()}" />' if isinstance(v, bool) else f'<string name="{k}">{html.escape(v)}</string>'
        x = x.replace('</map>', f'    {e}\n</map>')
    subprocess.run(['adb', 'shell', f"run-as {PKG} sh -c 'mkdir -p shared_prefs; cat > {p}'"], input=x, text=True)

def prefs(**kv):
    sh(f'am force-stop {PKG}'); time.sleep(1); write_prefs('display_preferences', {'design_style': 'expressive', 'currency_code@demo': 'BDT', 'app_font': FONT, **kv}); start()

ALL = ['HOME', 'BUDGET', 'ACCOUNTS', 'TRANSACTIONS', 'REPORTS', 'MANAGE', 'ADD', 'BILLS']
def tabs(*hidden):
    q = lambda l: '[' + ','.join(f'"{i}"' for i in l) + ']'
    sh(f'am force-stop {PKG}'); write_prefs('tab_bar_preferences', {'layout': f'{{"version":1,"order":{q(ALL)},"hidden":{q(hidden)}}}'})

def tab(t): tap(t, last=True); time.sleep(2.5)

def screen(w, h, d):
    SIZE[:] = [w, h]; sh(f'wm size {w}x{h}'); sh(f'wm density {d}'); time.sleep(3)

def setup():
    subprocess.run(['adb', 'wait-for-device'])
    sh('settings put global hide_error_dialogs 1'); sh('cmd uimode night ' + ('yes' if PART == 'dark' else 'no'))
    sh('cmd overlay enable com.android.internal.systemui.navbar.gestural')
    screen(1080, 2400, 420)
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

def budget():
    tab('Budget'); shot('budget'); swipe(); shot('budget-scrolled'); swipe(.4, .8)
    if tap('overspent', exact=False, tries=2): shot('cover-overspending'); back()
    tap('Groceries'); time.sleep(2); shot('budget-category'); back()
    if not has('Manage'): start()

def budget_views():
    prefs(budget_view='Plan'); tab('Budget'); shot('budget-plan')
    prefs(budget_view='Table', flat_budget_table=False); tab('Budget'); shot('budget-cards')
    prefs(budget_view='Table', flat_budget_table=True, layout_style='flat'); tab('Budget'); shot('flat-budget')
    tab('Accounts'); shot('flat-accounts'); tab('Home'); shot('flat-home')
    prefs(layout_style='card')

def home(): tab('Home'); shot('home'); swipe(); shot('home-scrolled')

def add():
    prefs(); tab('Budget')
    add_and_menu(); shot('add-menu')
    if tap('Expense', tries=2): time.sleep(2); shot('add-transaction')
    else: back()
    prefs(); tab('Budget'); add_and_menu()
    if tap('Transfer', tries=2): time.sleep(2); shot('add-transfer'); tap('Emergency Savings', tries=2); time.sleep(2); shot('add-transfer-chosen')

def accounts():
    prefs(); tab('Accounts'); shot('accounts'); swipe(); shot('accounts-scrolled'); swipe(.4, .8)
    ns = nodes(); print([n[0] for n in ns])
    if tap('Everyday Checking', tries=2):
        time.sleep(2); shot('account-register')
        if tap('Fresh Market', tries=2): time.sleep(2); shot('edit-transaction'); swipe(); shot('edit-transaction-scrolled')

def reports():
    prefs(reports_show_insights=False); tab('Reports'); time.sleep(3); shot('reports'); swipe(); shot('reports-2'); swipe(); shot('reports-3')
    prefs(reports_show_insights=True); tab('Reports'); time.sleep(3); shot('insights')
    for t in ['Spending', 'Trends', 'Net worth', 'Saved']:
        if tap(t, tries=2): time.sleep(2); shot('insights-' + t.lower().replace(' ', '-'))

def search():
    prefs(); widget('SEARCH'); shot('search'); sh('input text Market'); time.sleep(3); back(); shot('search-results')

def transactions():
    tabs('ADD', 'BILLS', 'HOME'); prefs(); tab('Transactions'); shot('transactions')
    c = [n for n in nodes() if n[0] == 'Slice House']
    if c:
        b = c[0][2]; x, y = (b[0]+b[2])//2, (b[1]+b[3])//2
        sh(f'input swipe {x} {y} {x} {y} 900'); time.sleep(2); shot('transactions-selected')

def favorites():
    for t, names in (('Budget', ['Groceries', 'Transport']), ('Accounts', ['Everyday Checking', 'Emergency Savings'])):
        for n in names:
            start(); tab(t)
            if not tap(n, tries=3): continue
            time.sleep(1.5)
            if not tap('avorite', exact=False, tries=1):
                m = [k for k in nodes() if k[3] and k[2][0] > SIZE[0] * .85 and k[2][3] < SIZE[1] * .15]
                if m: tap_at(m[-1][2]); tap('avorite', exact=False, tries=2)
            back(); back()

def rows():
    x = nodes(); out = []
    for n in x:
        if not n[3] or n[2][2] - n[2][0] < SIZE[0] * .6 or n[2][3] > SIZE[1] * .88 or n[2][1] < SIZE[1] * .1: continue
        inside = [m[0] for m in x if m[0] and m[2][0] >= n[2][0] and m[2][1] >= n[2][1] and m[2][3] <= n[2][3] and m[2][2] <= n[2][2]]
        if inside: out.append((inside[0], n[2]))
    return out

def manage():
    prefs(); tab('Manage'); shot('manage'); seen = {'Reports', 'Home', 'Haptic feedback', 'Close app', 'Wait'}
    for i in range(5):
        if i: swipe(); shot(f'manage-{i+1}')
        for title, b in rows():
            if title in seen: continue
            seen.add(title); tap_at(b, 3); name = 'manage-' + re.sub(r'\W+', '-', title.lower()).strip('-')
            print('page', title, flush=True); shot(name)
            if title in ('Appearance', 'Privacy & Security', 'About Actua', 'Transactions & Accounts', 'Credit Cards & Loans'): swipe(); shot(name + '-2'); swipe(); shot(name + '-3')
            back()
            if not has('Manage'): print('lost after', title); start(); tab('Manage'); [swipe() for _ in range(i)]

def manage_deeper():
    prefs(); tab('Manage')
    for page, items in {'Appearance': ['Accent color', 'Font', 'App icon', 'Widget style', 'Tab Bar', 'Saved looks', 'Home card background', 'Badge design'],}.items():
        for it in items:
            start(); tab('Manage')
            if tap(page, scroll=True) and tap(it, scroll=True, tries=7): time.sleep(2); shot('deeper-' + it.lower().replace(' ', '-'))
            prefs()

def tablet():
    screen(1600, 2560, 320); prefs(); time.sleep(3)
    for t in ['Budget', 'Home', 'Accounts', 'Reports', 'Manage']: tab(t); shot('tablet-' + t.lower())
    screen(2560, 1600, 320); prefs(); time.sleep(3)
    for t in ['Budget', 'Home', 'Reports']: tab(t); shot('tablet-wide-' + t.lower())
    tab('Budget'); tap('Groceries'); time.sleep(3); shot('tablet-wide-budget-pane')
    prefs(); tab('Reports'); time.sleep(3)
    if tap('Net Worth', tries=2): time.sleep(3); shot('tablet-wide-reports-pane')
    prefs()
    tab('Accounts'); shot('tablet-wide-accounts'); tap('Everyday Checking'); time.sleep(3); shot('tablet-wide-panes')

def record(name, act, secs=7):
    p = subprocess.Popen(['adb', 'shell', f'screenrecord --time-limit {secs} --size 540x1200 /sdcard/{name}.mp4'])
    time.sleep(1.5)
    try: act()
    finally:
        p.wait(); time.sleep(1); subprocess.run(['adb', 'pull', f'/sdcard/{name}.mp4', f'out/{name}.mp4'])

def find(t, exact=True):
    c = [n for n in nodes() if any((s == t) if exact else (t in s) for s in n[:2])]
    if not c: print('MISSING', t, flush=True); shot('missing-' + re.sub(r'\W', '', t))
    return c[0][2] if c else None

def quick(b, wait=2.5): sh(f'input tap {(b[0]+b[2])//2} {(b[1]+b[3])//2}'); time.sleep(wait)

def motion():
    """Clips with animations on, to see how things move. Everything is found before the recording starts."""
    for s in ('window_animation_scale', 'transition_animation_scale', 'animator_duration_scale'): sh(f'settings put global {s} 1')
    prefs(); tab('Budget')
    def in_out(b):
        if b: quick(b, 2.2); sh('input keyevent 4'); time.sleep(1.8)
    b = find('Groceries'); record('motion-category', lambda: in_out(b))
    start(); tab('Budget'); b = find('Search', exact=False); record('motion-search', lambda: in_out(b))
    start(); tab('Budget'); b = find('Next month', exact=False); record('motion-month', lambda: b and (quick(b, 1.8), quick(b, 1.8)))
    start(); tab('Home'); c = [n for n in nodes() if n[3] and n[2][2] - n[2][0] > SIZE[0] * .6 and SIZE[1] * .12 < n[2][1] and n[2][3] < SIZE[1] * .85]
    if c: record('motion-home-card', lambda: in_out(c[0][2]))
    start(); tabs_ = [find(t) for t in ('Accounts', 'Budget')]; record('motion-tabs', lambda: [quick(b, 1.5) for b in tabs_ if b])
    prefs(reports_show_insights=True); tab('Reports'); time.sleep(3)
    bs = [find(t) for t in ('Trends', 'Spending')]; record('motion-insights', lambda: [quick(b, 2.2) for b in bs if b])
    prefs(); tab('Accounts'); tap('Everyday Checking', tries=2); time.sleep(2); b = find('Fresh Market')
    record('motion-edit', lambda: in_out(b))

FAB_TABS = lambda: tabs('ADD', 'BILLS', 'TRANSACTIONS')
setup(); sh(f'am force-stop {PKG}'); write_prefs('supporter_perks', {'is_supporter': True}); prefs(); step(onboarding); FAB_TABS(); prefs()
if PART in ('main', 'dark'): step(favorites); prefs()
if PART == 'main': [step(f) for f in (home, budget, budget_views, add, accounts, reports, search, transactions)]
if PART == 'manage': step(manage_deeper); step(manage)
if PART == 'deeper': step(manage_deeper)
if PART == 'dark': [step(f) for f in (home, budget, add, accounts, reports, search, transactions)]
if PART == 'tablet': step(tablet)
if PART == 'motion': step(motion)

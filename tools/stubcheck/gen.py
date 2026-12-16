import re,os,collections,shutil
HERE=os.path.dirname(os.path.abspath(__file__))
BUILD=os.path.join(HERE,'build')
lines=open(os.path.join(HERE,'spec.txt'),encoding='utf-8').read().split('\n')
pkg=None; classes=collections.OrderedDict(); cur=None
for l in lines:
    l=l.strip()
    if not l or l.startswith('#'): continue
    if l.startswith('package '): pkg=l.split()[1]; continue
    if l.startswith('class '):
        decl=l[6:]
        m=re.search(r'(class|interface|enum)\s+([\w.]+)',decl); name=m.group(2)
        if '.' in name:
            top,inner=name.split('.',1); decl=decl.replace(name,inner,1)
            cur={'decl':decl,'members':[]}; classes[(pkg,top)]['nested'].append(cur)
        else:
            cur={'decl':decl,'members':[],'nested':[]}; classes[(pkg,name)]=cur
        cur['iface']=' interface ' in ' '+decl+' '
        continue
    if l=='end': cur=None; continue
    cur['members'].append(l)
def body(m,iface):
    if m.endswith(';') or m.endswith('}'): return m
    if iface: return m+';'
    rt=m.split('(')[0].split(); ret=rt[-2] if len(rt)>=2 else 'void'
    return m+(' {}' if ret=='void' else ' { throw new RuntimeException(); }')
def render(c,ind=''):
    out=ind+c['decl']+' {\n'
    for m in c['members']: out+=ind+'  '+body(m,c['iface'])+'\n'
    for n in c.get('nested',[]): out+=render(n,ind+'  ')
    return out+ind+'}\n'
shutil.rmtree(os.path.join(BUILD,'stubs'),ignore_errors=True)
for (p,t),c in classes.items():
    d=os.path.join(BUILD,'stubs',*p.split('.')); os.makedirs(d,exist_ok=True)
    open(f'{d}/{t}.java','w',encoding='utf-8').write(f'package {p};\n'+render(c))

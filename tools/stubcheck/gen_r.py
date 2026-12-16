import re,glob,os
HERE=os.path.dirname(os.path.abspath(__file__))
OUT=os.path.join(HERE,'build','gen','de','wichtelwuerfel','app')
os.makedirs(OUT,exist_ok=True)
os.chdir(os.path.join(HERE,'..','..','app','src','main'))
ids=set();layouts=set();draw=set();strings=set();mip=set();colors=set()
for f in glob.glob('res/layout/*.xml'):
    layouts.add(os.path.basename(f)[:-4]); ids|=set(re.findall(r'@\+id/(\w+)',open(f,encoding='utf-8').read()))
for f in glob.glob('res/drawable/*.xml'): draw.add(os.path.basename(f)[:-4])
for d in glob.glob('res/mipmap-*/*'): mip.add(os.path.basename(d).split('.')[0])
strings|=set(re.findall(r'name="(\w+)"',open('res/values/strings.xml',encoding='utf-8').read()))
colors|=set(re.findall(r'name="(\w+)"',open('res/values/colors.xml').read()))
def cls(n,items): return f"  public static final class {n} {{\n"+"".join(f"    public static final int {i}=0;\n" for i in sorted(items))+"  }\n"
open(os.path.join(OUT,'R.java'),'w').write("package de.wichtelwuerfel.app;\npublic final class R {\n"+cls("id",ids)+cls("layout",layouts)+cls("drawable",draw)+cls("string",strings)+cls("mipmap",mip)+cls("color",colors)+"}\n")
refs=set()
for f in glob.glob('res/**/*.xml',recursive=True)+['AndroidManifest.xml']:
    refs|=set(re.findall(r'@(drawable|string|color|layout|mipmap|dimen|style|xml)/([\w.]+)',open(f,encoding='utf-8').read()))
dimens=set(re.findall(r'name="(\w+)"',open('res/values/dimens.xml').read()))
styles=set(re.findall(r'style name="([\w.]+)"',open('res/values/themes.xml').read()))
xmls={os.path.basename(f)[:-4] for f in glob.glob('res/xml/*.xml')}
known={'drawable':draw,'string':strings,'color':colors,'layout':layouts,'mipmap':mip,'dimen':dimens,'style':styles,'xml':xmls}
m=[r for r in refs if r[1] not in known[r[0]]]
if m: print("MISSING RES:",m)

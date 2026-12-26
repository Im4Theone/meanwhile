"""Keeps the lines that belong to one Minecraft version and loader, and drops the rest."""
import re
def num(v):
    p=[int(x) for x in v.split('.')]+[0,0]
    return p[0]*10000+p[1]*100+p[2]
def truth(cond,mc,loader):
    for alt in cond.split('||'):
        if all(one(c.strip(),mc,loader) for c in alt.split('&&')): return True
    return False
def one(c,mc,loader):
    m=re.fullmatch(r'MC(>=|<)(\d+)',c)
    if m: return mc>=int(m[2]) if m[1]=='>=' else mc<int(m[2])
    assert c in('FABRIC','FORGE','NEOFORGE'),c
    return c==loader.upper()
def process(text,mc,loader):
    out=[];st=[]   # [active now, already taken, parent active]
    for l in text.split('\n'):
        s=l.strip()
        if s.startswith('//#if '):
            up=all(x[0] for x in st);t=truth(s[6:],mc,loader);st.append([t,t]);continue
        if s.startswith('//#elseif '):
            t=not st[-1][1] and truth(s[10:],mc,loader);st[-1]=[t,st[-1][1] or t];continue
        if s=='//#else': st[-1]=[not st[-1][1],True];continue
        if s=='//#endif': st.pop();continue
        assert not s.startswith('//#'),l
        if all(x[0] for x in st): out.append(l)
    assert not st
    return '\n'.join(out)

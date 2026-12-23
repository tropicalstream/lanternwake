"""Models every toy on the rides as jointed parts and packs them for the app.
   blender -b --factory-startup -P tools/forge.py            -> app/src/main/assets/toys.bin
Engine axes are used throughout: x right, y up, z towards the viewer. Figures face +z. Metres.
Pack: 'TOY1', count, then per part: name, pivot xyz, bounding radius, first vertex, vertex count, first index, index count; then vertices (pos 3f, normal 4b, rgba 4B) and u32 indices.
Vertex alpha is how much the paint glows by itself."""
import bpy, bmesh, math, os, struct, sys, time
from mathutils import Vector as V, Matrix, Euler
from mathutils.bvhtree import BVHTree
HERE = os.path.dirname(os.path.abspath(__file__)); OUT = os.path.join(HERE, '..', 'app', 'src', 'main', 'assets', 'toys.bin')
pi = math.pi
CREAM=(.93,.84,.68); CORAL=(.88,.46,.36); AMBER=(.93,.68,.32); TEAL=(.30,.64,.61); PLUM=(.56,.38,.58); SAGE=(.52,.68,.42); DUSK=(.38,.50,.74); WALNUT=(.47,.30,.19); BRASS=(.84,.65,.32); ROSE=(.90,.62,.60); MINT=(.62,.84,.72); INK=(.13,.09,.10); MOSS=(.32,.48,.32); SKY=(.60,.75,.90); LILAC=(.72,.64,.88); SAND=(.76,.62,.44); STONE=(.44,.43,.50); FUR=(.60,.40,.26); WHITE=(.95,.92,.86)

def rot(r): return Euler([math.radians(a) for a in r]).to_matrix().to_4x4()
class P:   # a painted primitive: verts, faces, colour, glow
    sheet=False; hard=False
    def __init__(s, v, f, c, g=0.): s.v=[V(a) for a in v]; s.f=f; s.c=c; s.g=g
    def at(s, p=(0,0,0), r=(0,0,0), k=1):
        k=(k,k,k) if isinstance(k,(int,float)) else k; m=Matrix.Translation(p)@rot(r)@Matrix.Diagonal((*k,1)); s.v=[m@a for a in s.v]
        if k[0]*k[1]*k[2]<0: s.f=[tuple(reversed(f)) for f in s.f]
        return s
def _crisp(p): p.hard=True; return p
P.crisp=_crisp
def lathe(prof, c, n=16, g=0., lobes=0, deep=0., a0=0, a1=2*pi):
    full=abs(a1-a0-2*pi)<1e-6; m=n if full else n+1; v=[]; f=[]
    for r,y in prof:
        for i in range(m):
            a=a0+(a1-a0)*i/n; q=r*(1+deep*math.cos(a*lobes)) if lobes else r; v.append((q*math.sin(a),y,q*math.cos(a)))
    for j in range(len(prof)-1):
        for i in range(n):
            k=(i+1)%m; f.append((j*m+i,j*m+k,(j+1)*m+k,(j+1)*m+i))
    if full:
        if prof[0][0]>1e-4: f.append(tuple(reversed(range(m))))
        if prof[-1][0]>1e-4: f.append(tuple((len(prof)-1)*m+i for i in range(m)))
    return P(v,f,c,g)
def ball(p, r, c, g=0., n=14, turn=(0,0,0)):
    r=(r,r,r) if isinstance(r,(int,float)) else r; h=max(5,n//2)
    return lathe([(max(1e-5,math.sin(pi*i/h)),-math.cos(pi*i/h)) for i in range(h+1)],c,n,g).at(p,turn,r)
def tube(pts, rad, c, n=8, g=0.):
    pts=[V(p) for p in pts]; rad=rad if isinstance(rad,(list,tuple)) else [rad]*len(pts); v=[]; f=[]; up=V((0,0,1))
    for i,p in enumerate(pts):
        d=(pts[min(i+1,len(pts)-1)]-pts[max(i-1,0)]).normalized(); s=d.cross(up)
        if s.length<.1: s=d.cross(V((1,0,0)))
        s.normalize(); u=s.cross(d).normalized(); up=u if abs(u.dot(d))<.9 else up
        for k in range(n): a=2*pi*k/n; v.append(p+(s*math.cos(a)+u*math.sin(a))*rad[i])
    for j in range(len(pts)-1):
        for k in range(n): q=(k+1)%n; f.append((j*n+k,j*n+q,(j+1)*n+q,(j+1)*n+k))
    f.append(tuple(reversed(range(n)))); f.append(tuple((len(pts)-1)*n+k for k in range(n))); return P(v,f,c,g)
def box(p, s, c, g=0., r=(0,0,0)):
    x,y,z=[a/2 for a in s]; v=[(i*x,j*y,k*z) for k in (-1,1) for j in (-1,1) for i in (-1,1)]
    return P(v,[(0,2,3,1),(4,5,7,6),(0,1,5,4),(2,6,7,3),(0,4,6,2),(1,3,7,5)],c,g).at(p,r).crisp()
def slab(poly, th, c, g=0.):   # flat outline in xy, thick in z
    n=len(poly); v=[(x,y,th/2) for x,y in poly]+[(x,y,-th/2) for x,y in poly]
    return P(v,[tuple(range(n)),tuple(reversed(range(n,2*n)))]+[(i,n+i,n+(i+1)%n,(i+1)%n) for i in range(n)],c,g)
def ring(R, r, c, n=20, m=8, g=0.):
    v=[];f=[]
    for i in range(n):
        a=2*pi*i/n
        for j in range(m): b=2*pi*j/m; q=R+r*math.cos(b); v.append((q*math.cos(a),q*math.sin(a),r*math.sin(b)))
    for i in range(n):
        for j in range(m): k=(i+1)%n; l=(j+1)%m; f.append((i*m+j,k*m+j,k*m+l,i*m+l))
    return P(v,f,c,g)
def cog(R, teeth, th, c):
    o=[]
    for i in range(teeth):
        for a,q in ((0,.84),(.22,1),(.5,1),(.72,.84)): t=2*pi*(i+a)/teeth; o.append((R*q*math.cos(t),R*q*math.sin(t)))
    return slab(o,th,c)
def star(R, r, n, th, c, g=0.):
    pts=[((R if i%2==0 else r)*math.sin(pi*i/n),(R if i%2==0 else r)*math.cos(pi*i/n)) for i in range(2*n)]
    v=[(x,y,0) for x,y in pts]+[(0,0,th),(0,0,-th)]; m=2*n
    return P(v,[(i,m,(i+1)%m) for i in range(m)]+[((i+1)%m,m+1,i) for i in range(m)],c,g)
def cloth(fn, nu, nv, c, g=0.):   # two-sided sheet
    v=[fn(i/nu,j/nv) for j in range(nv+1) for i in range(nu+1)]; n=len(v); w=nu+1
    f=[(j*w+i,j*w+i+1,(j+1)*w+i+1,(j+1)*w+i) for j in range(nv) for i in range(nu)]
    p=P(list(v),f,c,g); p.sheet=True; return p   # the shader lights whichever side faces the rider
def eyes(x,y,z,r,lash=None):
    o=[]
    for s in (-1,1): o+=[ball((s*x,y,z),(r,r*1.15,r*.6),INK,n=8),ball((s*x+r*.3,y+r*.42,z+r*.5),r*.3,WHITE,.9,n=6)]
    return o

parts=[]
def mesh_of(prims):
    me=bpy.data.meshes.new('m'); v=[];f=[]
    for p in prims: b=len(v); v+=p.v; f+=[tuple(b+i for i in q) for q in p.f]
    me.from_pydata(v,[],f); me.update()
    if all(p.sheet for p in prims): return me
    bm=bmesh.new(); bm.from_mesh(me); bmesh.ops.recalc_face_normals(bm,faces=bm.faces); bm.to_mesh(me); bm.free(); return me
def bake(me, mods):
    o=bpy.data.objects.new('o',me); bpy.context.scene.collection.objects.link(o)
    for kind,kw in mods:
        m=o.modifiers.new(kind,kind)
        for k,x in kw.items(): setattr(m,k,x)
    bpy.context.view_layer.update(); r=bpy.data.meshes.new_from_object(o.evaluated_get(bpy.context.evaluated_depsgraph_get())); bpy.data.objects.remove(o); return r
DIRS=[V((math.cos(i*2.39996)*math.sqrt(1-((i+.5)/28)**2),math.sin(i*2.39996)*math.sqrt(1-((i+.5)/28)**2),(i+.5)/28)) for i in range(28)]
def part(name, prims, pivot=(0,0,0), melt=0, tris=0, bevel=0., sharp=38, ao=1., extra=()):
    """melt: voxel size that fuses the prims into one sculpted skin. extra: crisp prims added afterwards (eyes, buttons)."""
    piv=V(pivot); soft=[]
    if melt:
        me=bake(mesh_of(prims),[('REMESH',dict(mode='VOXEL',voxel_size=melt)),('SMOOTH',dict(factor=.5,iterations=5))])
        n=sum(len(p.vertices)-2 for p in me.polygons)
        if tris and n>tris: me=bake(me,[('DECIMATE',dict(ratio=tris/n))])
        trees=[(BVHTree.FromPolygons(p.v,p.f),p) for p in prims]
        def paint(co):
            best=min(trees,key=lambda t:(t[0].find_nearest(co)[3] or 9) if t[0].find_nearest(co)[0] is not None else 9)[1]; return (*best.c,best.g)
        soft=[(me,paint)]; prims=list(extra)
    else: prims=list(prims)+list(extra)
    for p in prims:
        me=mesh_of([p]); me=bake(me,[('BEVEL',dict(width=bevel,segments=2,limit_method='ANGLE'))]) if bevel and p.hard else me
        soft.append((me,(lambda q:(lambda co:(*q.c,q.g)))(p)))
    allv=[];allf=[]
    for me,_ in soft: b=len(allv); allv+=[x.co.copy() for x in me.vertices]; allf+=[tuple(b+i for i in q.vertices) for q in me.polygons]
    tree=BVHTree.FromPolygons(allv,allf); size=max((a-piv).length for a in allv); vb={};verts=[];idx=[]
    for me,paint in soft:
        me.set_sharp_from_angle(angle=math.radians(sharp)); me.calc_loop_triangles(); cn=me.corner_normals; cols=[paint(x.co) for x in me.vertices]; shade={}
        for t in me.loop_triangles:
            for li in t.loops:
                vi=me.loops[li].vertex_index; co=me.vertices[vi].co; n=V(cn[li].vector); key=(vi,round(n.x,1),round(n.y,1),round(n.z,1),id(me))
                if key not in vb:
                    if (vi,key[1:4]) not in shade:
                        z=n if n.length>.1 else V((0,1,0)); x=z.orthogonal().normalized(); y=z.cross(x); hit=0.
                        for d in DIRS:
                            h=tree.ray_cast(co+z*size*.012,x*d.x+y*d.y+z*d.z,size*.45)
                            if h[0] is not None: hit+=1-h[3]/(size*.45)
                        shade[(vi,key[1:4])]=1-ao*.72*hit/len(DIRS)
                    k=shade[(vi,key[1:4])]; c=cols[vi]; vb[key]=len(verts); verts.append((co-piv,n,[c[0]*k,c[1]*k,c[2]*k,c[3]]))
                idx.append(vb[key])
    parts.append((name,piv,size,verts,idx))
def mirror(name, prims, pivot, **k):   # left (x<0 is the figure's right hand) and right copies
    part(name+'R',prims(1),(pivot[0],pivot[1],pivot[2]),**k); part(name+'L',prims(-1),(-pivot[0],pivot[1],pivot[2]),**k)

T0=time.time()
# ---- Acorn folk: the wind-up choir and the passengers
part('acorn.body',[ball((0,.27,0),(.19,.25,.17),CREAM),ball((0,.12,0),(.17,.12,.15),CORAL),ring(.115,.045,TEAL,14,6).at((0,.47,0),(90,0,0)),ball((-.08,.02,.05),(.07,.04,.1),WALNUT),ball((.08,.02,.05),(.07,.04,.1),WALNUT)],melt=.022,tris=420,extra=[ball((0,.33,.165),.017,BRASS,.2,6),ball((0,.24,.172),.017,BRASS,.2,6)])
PEACH=(.97,.77,.62)
part('acorn.head',[ball((0,.66,0),(.18,.175,.165),PEACH),ball((0,.645,.168),.024,CORAL),lathe([(.2,.735),(.212,.775),(.175,.855),(.08,.9),(.001,.91)],WALNUT,14),tube([(0,.89,0),(.01,.95,0),(.04,.99,0)],[.025,.02,.022],WALNUT)],(0,.49,0),melt=.02,tris=480,ao=.55,extra=eyes(.068,.685,.153,.027)+[ball((s*.115,.628,.122),(.036,.026,.02),CORAL,.2,8) for s in (-1,1)]+[tube([(s*.052,.728,.158),(s*.07,.74,.153),(s*.09,.732,.144)],.006,WALNUT,4) for s in (-1,1)])
part('acorn.mouth',[tube([(-.036,.012,-.004),(-.02,-.004,.002),(0,-.01,.004),(.02,-.004,.002),(.036,.012,-.004)],[.006,.011,.013,.011,.006],(.55,.14,.14),6,.1)],ao=0)
mirror('acorn.arm',lambda s:[tube([(s*.16,.4,0),(s*.25,.32,.03),(s*.29,.2,.07)],[.045,.042,.036],CREAM),ball((s*.3,.17,.08),.05,CORAL)],(.16,.4,0),melt=.018,tris=150)
part('acorn.key',[tube([(0,.3,-.15),(0,.3,-.28)],.014,BRASS),ring(.045,.014,BRASS,10,6).at((.055,.3,-.29)),ring(.045,.014,BRASS,10,6).at((-.055,.3,-.29))],(0,.3,-.15))
# ---- Clockwork Orchard
part('tulip.stem',[tube([(0,0,0),(.03,.35,0),(-.02,.7,0),(.02,.95,0),(.1,1.0,.06)],[.03,.026,.022,.02,.018],SAGE),cloth(lambda u,v:(.05+.3*v,.1+.5*v-.35*v*v,(u-.5)*.16*math.sin(pi*min(1,v*.9+.1))),4,6,MOSS),cloth(lambda u,v:(-.05-.26*v,.2+.5*v-.4*v*v,(u-.5)*.15*math.sin(pi*min(1,v*.9+.1))),4,6,MOSS)])
part('tulip.bell',[lathe([(.02,0),(.09,-.03),(.13,-.12),(.135,-.22),(.17,-.31),(.155,-.31),(.12,-.21),(.1,-.1),(.02,-.03)],WHITE,18,.18,6,.09),ring(.15,.012,BRASS,18,5,.3).at((0,-.3,0),(90,0,0))],sharp=60)
part('tulip.clapper',[tube([(0,0,0),(0,-.27,0)],.008,BRASS,5),ball((0,-.29,0),.035,BRASS,.4,8)])
part('beetle.body',[ball((0,.3,0),(.3,.26,.32),TEAL),ball((0,.1,.02),(.24,.12,.28),PLUM)]+[tube([(s*.2,.14,z),(s*.36,.1,z*1.3),(s*.38,0,z*1.4)],[.03,.025,.03],INK) for s in (-1,1) for z in (-.16,.02,.2)],melt=.026,tris=520,extra=[lathe([(.2,.48),(.22,.5),(.22,.6),(.2,.615),(.19,.6),(.001,.605)],BRASS,18),lathe([(.19,.612),(.001,.614)],CREAM,18,.25)])
part('beetle.head',[ball((0,.3,.36),(.15,.14,.12),PLUM),tube([(-.06,.42,.38),(-.12,.52,.42),(-.18,.54,.46)],[.014,.012,.02],INK),tube([(.06,.42,.38),(.12,.52,.42),(.18,.54,.46)],[.014,.012,.02],INK)],(0,.3,.28),melt=.016,tris=260,extra=eyes(.07,.33,.46,.03))
mirror('beetle.arm',lambda s:[tube([(s*.26,.38,.12),(s*.4,.55,.16),(s*.3,.8,.08)],[.032,.028,.024],PLUM),tube([(s*.3,.8,.08),(s*.1,.9,.02)],.012,WALNUT),ball((s*.08,.91,.015),.05,CREAM)],(.26,.38,.12),melt=.016,tris=200)
part('parasol.pole',[tube([(0,0,0),(0,1.42,0)],.018,CREAM),ball((0,1.45,0),.03,BRASS,.3,8),lathe([(.12,0),(.12,.03),(.03,.06)],WALNUT,12)])
def canopy(a,b): return [lathe([(.02,0),(.25,-.05),(.46,-.16),(.6,-.32),(.585,-.32),(.45,-.18),(.24,-.075),(.02,-.03)],a if i%2 else b,2,.05,a0=2*pi*i/12,a1=2*pi*(i+1)/12) for i in range(12)]
part('parasol.top',canopy(CORAL,CREAM)+[ball((.6*math.sin(2*pi*i/12),-.34,.6*math.cos(2*pi*i/12)),.022,BRASS,.6,6) for i in range(12)],sharp=60)
part('snail.body',[ball((0,.07,0),(.11,.07,.3),SAND),tube([(0,.09,.2),(0,.24,.3),(0,.34,.32)],[.08,.065,.07],SAND),tube([(-.03,.37,.33),(-.07,.48,.36)],[.016,.014],SAND),tube([(.03,.37,.33),(.07,.48,.36)],[.016,.014],SAND)],melt=.018,tris=320,extra=[ball((-.07,.49,.365),.024,INK,0,8),ball((.07,.49,.365),.024,INK,0,8),ball((-.065,.5,.385),.008,WHITE,1,5),ball((.075,.5,.385),.008,WHITE,1,5)])
part('snail.shell',[tube([(0,.27+.2*math.exp(-a*.16)*math.sin(a),.2*math.exp(-a*.16)*math.cos(a)-.04) for a in [i*.42 for i in range(38)]],[.115*math.exp(-i*.42*.12) for i in range(38)],ROSE,9)],(0,.1,-.04),melt=.02,tris=460,extra=[ball((s*.1,.27,-.04),(.02,.05,.05),AMBER,.4,8) for s in (-1,1)])
part('turntable',[lathe([(.62,0),(.64,.03),(.64,.07),(.6,.09),(.001,.09)],WALNUT,24),ring(.61,.018,BRASS,24,5,.3).at((0,.09,0),(90,0,0))])
part('house.wall',[box((0,.5,0),(.8,1.,.5),CREAM),slab([(-.5,1.),(.5,1.),(.0,1.55)],.56,CORAL),box((-.38,.5,.255),(.05,1.,.03),WALNUT),box((.38,.5,.255),(.05,1.,.03),WALNUT),box((0,.98,.255),(.8,.05,.03),WALNUT),box((0,.02,.27),(.9,.08,.6),STONE),box((.26,1.42,0),(.12,.34,.12),WALNUT)],bevel=.012)
part('house.pane',[box((0,.66,.252),(.34,.34,.02),AMBER,1.)],(0,.66,.252),ao=0)
mirror('house.shutter',lambda s:[box((s*.09,.66,.275),(.17,.36,.02),TEAL),box((s*.09,.74,.288),(.12,.03,.01),MINT),box((s*.09,.66,.288),(.12,.03,.01),MINT),box((s*.09,.58,.288),(.12,.03,.01),MINT)],(.175,.66,.275),bevel=.005)
part('vane',[tube([(0,0,0),(0,.34,0)],.012,BRASS),slab([(-.3,.3),(-.16,.36),(-.02,.44),(.14,.42),(.26,.35),(.14,.28),(-.02,.26),(-.16,.33),(-.3,.42)],.02,BRASS,.25),ball((.16,.36,.012),.014,INK,0,6)])
part('tree',[tube([(0,0,0),(.03,.5,0),(-.02,1.,0)],[.1,.07,.05],WALNUT),ball((0,1.35,0),(.5,.42,.46),MOSS),ball((.3,1.12,.1),(.3,.25,.3),SAGE),ball((-.32,1.18,.05),(.32,.27,.3),SAGE),ball((.05,1.7,0),(.3,.25,.28),SAGE)],melt=.05,tris=460,extra=[ball((.42*math.sin(a),1.3+.3*math.cos(a*2.3),.34+.08*math.cos(a)),.045,AMBER,.7,7) for a in (-1.2,-.5,.1,.7,1.3)])
part('flower',[tube([(0,0,0),(.02,.22,0)],.01,SAGE,5),ball((.02,.25,0),.03,AMBER,.5,7)]+[ball((.02+.055*math.cos(a),.25+.055*math.sin(a),0),(.034,.034,.012),WHITE,.12,7) for a in [i*pi/3 for i in range(6)]])
part('mushroom',[lathe([(.07,0),(.05,.12),(.06,.24),(.001,.25)],CREAM,10),lathe([(.05,.21),(.2,.2),(.21,.24),(.15,.33),(.05,.38),(.001,.385)],CORAL,14,.12)]+[ball((.13*math.sin(a),.31,.13*math.cos(a)),(.03,.02,.03),WHITE,.4,6) for a in (0,1.3,2.5,3.8,5.1)])
part('fern',[cloth(lambda u,v,a=a:(math.sin(a)*v*.42+math.cos(a)*(u-.5)*.1*math.sin(pi*(v*.88+.1)),.5*v-.34*v*v,math.cos(a)*v*.42-math.sin(a)*(u-.5)*.1*math.sin(pi*(v*.88+.1))),2,5,MOSS) for a in [i*2*pi/7 for i in range(7)]])
part('rock',[ball((0,.12,0),(.34,.2,.28),STONE),ball((.2,.08,.08),(.2,.14,.2),STONE),ball((-.2,.07,-.05),(.2,.12,.2),PLUM)],melt=.05,tris=130)
part('moon',[lathe([(.001,-.1),(.8,-.1),(.95,-.05),(1.,0),(.95,.06),(.8,.13),(.4,.2),(.001,.23)],CREAM,34,.26).at((0,0,0),(90,0,0)),ball((0,-.05,.23),(.09,.12,.12),CREAM,.3),ball((-.42,-.18,.15),(.15,.1,.06),ROSE,.4),ball((.42,-.18,.15),(.15,.1,.06),ROSE,.4),tube([(-.26,-.38,.18),(-.12,-.46,.2),(.12,-.46,.2),(.26,-.38,.18)],.026,CORAL,6,.2)],ao=.7)
part('moon.lid',[ball((0,0,0),(.13,.13,.05),ROSE,.35,14),tube([(-.12,-.07,.045),(0,-.12,.05),(.12,-.07,.045)],.012,WALNUT,5)],ao=0)
part('moon.eye',[ball((0,0,0),(.11,.12,.05),DUSK,.1,14),ball((.03,.04,.045),.03,WHITE,1,7)],ao=0)
part('gear',[cog(.5,14,.09,BRASS),ring(.3,.03,AMBER,18,6).at((0,0,.045)),ball((0,0,.03),(.1,.1,.08),WALNUT,0,10)]+[ball((.36*math.cos(a),.36*math.sin(a),.05),.025,CREAM,.3,6) for a in [i*pi/3 for i in range(6)]])
part('moth.body',[ball((0,0,0),(.05,.05,.14),CREAM,.15,10),ball((0,.02,.15),.05,ROSE,.15,8),tube([(-.02,.06,.17),(-.07,.13,.22)],.007,CREAM,4,.3),tube([(.02,.06,.17),(.07,.13,.22)],.007,CREAM,4,.3)])
mirror('moth.wing',lambda s:[cloth(lambda u,v:(s*(.04+.36*u),.0+.012*math.sin(6*u),.16-.34*v*(1-.35*u)+.1*math.sin(pi*u)),5,4,LILAC,.34),ball((s*.27,.012,.04),(.05,.012,.05),AMBER,.7,8)],(.04,0,.03),ao=0)
part('star',[star(.5,.22,5,.13,CREAM,.85)],ao=0)
part('bowl',[lathe([(.5,0),(.42,.05),(.14,.12),(.12,.34),(.5,.5),(.72,.62),(.74,.67),(.7,.67),(.45,.55),(.001,.5)],MINT,24),ring(.72,.02,BRASS,24,5,.4).at((0,.67,0),(90,0,0))],sharp=50)
part('drop',[ball((0,0,0),(1,1,1),SKY,.6,8)],ao=0)
part('carousel.base',[lathe([(1.5,0),(1.55,.05),(1.55,.16),(1.45,.22),(.001,.22)],CORAL,32),ring(1.52,.03,BRASS,32,5,.35).at((0,.17,0),(90,0,0)),tube([(0,.2,0),(0,2.2,0)],.1,CREAM,12)])
part('carousel.top',[lathe([(.1,.75),(.55,.5),(1.1,.2),(1.65,0),(1.62,-.04),(.1,.05)],AMBER if i%2 else CREAM,2,.08,a0=2*pi*i/16,a1=2*pi*(i+1)/16) for i in range(16)]+[ball((1.64*math.sin(2*pi*i/16),-.05,1.64*math.cos(2*pi*i/16)),.05,AMBER,1.,6) for i in range(16)]+[star(.18,.08,5,.05,BRASS,.6).at((0,.92,0))],sharp=60)
part('fox.body',[ball((0,.42,0),(.13,.14,.27),CORAL),ball((0,.4,.16),(.115,.13,.13),CREAM)]+[tube([(s*.07,.36,z),(s*.08,.2,z+.02),(s*.08,.06,z+.06)],[.05,.04,.035],CORAL if z<0 else WALNUT) for s in (-1,1) for z in (-.17,.17)],melt=.02,tris=460,extra=[box((0,.55,-.02),(.2,.03,.2),TEAL),tube([(0,.2,0),(0,1.9,0)],.016,BRASS,6,.15)])
part('fox.head',[ball((0,.62,.3),(.12,.11,.12),CORAL),ball((0,.58,.42),(.055,.05,.1),CREAM),lathe([(.05,0),(.001,.14)],CORAL,6).at((-.075,.69,.28)),lathe([(.05,0),(.001,.14)],CORAL,6).at((.075,.69,.28)),ball((0,.5,.22),(.08,.1,.09),CORAL)],(0,.5,.2),melt=.016,tris=360,extra=eyes(.05,.64,.4,.017)+[ball((0,.6,.52),.022,INK,0,7)])
part('fox.tail',[tube([(0,.42,-.24),(0,.5,-.4),(0,.66,-.5),(0,.82,-.5)],[.04,.075,.08,.03],CORAL),ball((0,.8,-.5),(.05,.09,.05),CREAM)],(0,.42,-.24),melt=.02,tris=160)
# ---- Brine Lantern Company
part('otter.body',[ball((0,.36,0),(.19,.33,.16),FUR),ball((0,.34,.06),(.14,.26,.13),SAND),ball((-.1,.04,.06),(.08,.05,.13),FUR),ball((.1,.04,.06),(.08,.05,.13),FUR),tube([(0,.1,-.1),(0,.06,-.3),(.05,.05,-.5)],[.1,.07,.03],FUR),ring(.12,.05,DUSK,14,6).at((0,.63,0),(90,0,0))],melt=.024,tris=480)
part('otter.head',[ball((0,.82,0),(.15,.135,.14),FUR),ball((0,.78,.1),(.085,.06,.07),SAND),ball((-.12,.91,-.01),.04,FUR),ball((.12,.91,-.01),.04,FUR),lathe([(.16,.9),(.17,.92),(.12,.98),(.13,1.02),(.001,1.04)],DUSK,12)],(0,.68,0),melt=.017,tris=460,extra=eyes(.06,.84,.125,.02)+[ball((0,.81,.175),(.028,.02,.018),INK,0,8),ball((0,.99,.12),.02,BRASS,.4,6)]+[tube([(s*.04,.785,.16),(s*.15,.785+d,.15)],.004,CREAM,3) for s in (-1,1) for d in (-.02,.02)])
mirror('otter.arm',lambda s:[tube([(s*.16,.58,0),(s*.27,.48,.08),(s*.28,.36,.2)],[.055,.05,.042],DUSK),ball((s*.28,.34,.23),.055,FUR)],(.16,.58,0),melt=.018,tris=150)
part('crane',[tube([(.7,0,1.),(.7,2.3,1.)],[.06,.045],WALNUT),tube([(.8,2.25,1.),(-.15,2.35,1.)],.04,WALNUT),tube([(.7,1.7,1.),(.3,2.28,1.)],.025,WALNUT),ring(.08,.025,BRASS,12,6).at((-.05,2.24,1.),(0,90,0))])
part('buoy',[lathe([(.001,-.12),(.2,-.08),(.26,.04),(.2,.14),(.08,.2),(.03,.5),(.001,.5)],CORAL,14),ring(.245,.02,CREAM,14,5,.1).at((0,.05,0),(90,0,0)),tube([(0,.48,0),(0,.86,.0),(0,.9,.1)],.014,BRASS,6)])
part('barrel',[lathe([(.2,0),(.24,.1),(.27,.3),(.24,.5),(.2,.6),(.18,.6),(.18,.57),(.001,.57)],WALNUT,16)]+[ring(r,.012,BRASS,16,4).at((0,y,0),(90,0,0)) for r,y in ((.235,.1),(.27,.24),(.27,.36),(.235,.5))])
part('crate',[box((0,.22,0),(.44,.44,.44),SAND)]+[box((0,y,.222),(.46,.05,.03),WALNUT) for y in (.03,.41)]+[box((x,.22,.222),(.05,.42,.03),WALNUT) for x in (-.2,.2)],bevel=.008)
part('capstan',[lathe([(.3,0),(.26,.08),(.16,.16),(.15,.5),(.25,.6),(.27,.74),(.001,.76)],WALNUT,16),ring(.26,.016,BRASS,16,5,.2).at((0,.66,0),(90,0,0))]+[tube([(.2*math.sin(a),.67,.2*math.cos(a)),(.72*math.sin(a),.67,.72*math.cos(a))],.024,SAND,6) for a in [i*pi/2 for i in range(4)]])
part('crab.body',[ball((0,.2,0),(.27,.13,.18),CORAL)]+[tube([(s*.2,.17,z),(s*.36,.2,z*1.4),(s*.42,.0,z*1.6)],[.03,.026,.014],CORAL) for s in (-1,1) for z in (-.1,.0,.1)]+[tube([(s*.07,.28,.1),(s*.08,.4,.13)],[.018,.016],CORAL) for s in (-1,1)],melt=.02,tris=480,extra=eyes(.08,.42,.145,.034)+[tube([(-.07,.18,.18),(0,.155,.19),(.07,.18,.18)],.008,INK,4)])
mirror('crab.arm',lambda s:[tube([(s*.24,.24,.06),(s*.38,.34,.12),(s*.36,.5,.16)],[.04,.034,.04],CORAL),ball((s*.35,.58,.17),(.085,.1,.06),CORAL)],(.24,.24,.06),melt=.018,tris=180)
part('crab.claw',[ball((0,.05,0),(.032,.085,.035),ROSE),ball((0,.12,.0),(.018,.04,.02),CREAM)],melt=.012,tris=90)
part('octo.head',[ball((0,.75,-.05),(.38,.46,.36),PLUM),ball((0,.36,.02),(.3,.2,.28),PLUM),ball((0,.42,.27),(.09,.06,.05),ROSE)],melt=.035,tris=560,extra=eyes(.14,.56,.285,.055)+[ball((.2*math.sin(a)-.05,.95+.12*math.cos(a),.24),(.04,.04,.02),LILAC,.5,7) for a in (.4,1.6,2.7)]+[ring(.16,.02,BRASS,16,5,.3).at((.0,1.18,-.04),(90,0,0)),lathe([(.13,1.17),(.13,1.38),(.001,1.39)],INK,14)])
part('octo.seg',[ball((0,0,0),(1,1,1),PLUM,.04,9),ball((0,-.5,.45),(.36,.36,.36),ROSE,.25,6)],ao=.2)
part('pipe',[lathe([(.02,0),(.07,.14),(.07,1.),(.085,1.02),(.075,1.02),(.06,.98),(.001,.98)],BRASS,12),box((0,.2,.066),(.07,.07,.02),INK)])
part('organ',[box((0,.35,0),(1.9,.7,.6),WALNUT),box((0,.72,.3),(1.6,.05,.3),CREAM,.1),box((0,.72,.44),(1.64,.09,.03),BRASS),slab([(-1.1,.7),(-1.1,1.1),(-.8,1.3),(.8,1.3),(1.1,1.1),(1.1,.7)],.2,WALNUT)][:3]+[box((-.75+.1*i,.755,.28),(.05,.03,.2),INK) for i in range(16) if i%7 not in (2,6)],bevel=.012)
hull=[(-2.1,1.05,.15),(-1.9,.95,.5),(-1.2,.75,.68),(0,.62,.75),(1.1,.78,.62),(1.8,1.05,.3),(2.25,1.3,.03)]
def hullp(c,w0=1.,y0=0.):
    v=[];f=[];n=9
    for x,t,w in hull:
        for k in range(n): a=-pi/2+pi*k/(n-1); v.append((x,(t if abs(math.sin(a))>.99 else t*(1-math.cos(a)**.8))+y0,w*w0*(abs(math.sin(a))**.7)*(1 if a>0 else -1)))
    for j in range(len(hull)-1):
        for k in range(n-1): f.append((j*n+k,(j+1)*n+k,(j+1)*n+k+1,j*n+k+1))
    return P(v,f,c)
part('organ.back',[slab([(-1.3,0),(-1.3,.8),(-.9,1.0),(.9,1.0),(1.3,.8),(1.3,0)],.24,WALNUT),box((0,.9,.13),(2.1,.05,.04),BRASS,.1)],bevel=.015)
part('ship.hull',[hullp(WALNUT),box((-.1,.6,0),(3.2,.05,1.05),SAND),box((-1.75,1.12,0),(.62,.42,.82),CORAL),box((-2.07,1.15,0),(.03,.24,.6),AMBER,1.),box((-1.75,1.36,0),(.72,.06,.94),BRASS),tube([(2.1,1.25,0),(2.9,1.65,0)],[.05,.025],SAND),ball((2.93,1.67,0),.07,AMBER,1.,8)]+[box((x,.5,s*.735),(.2,.17,.03),INK) for s in (-1,1) for x in (-.8,-.2,.4)]+[tube([(x,t+.02,s*w) for x,t,w in hull],.03,BRASS,6,.12) for s in (-1,1)],sharp=30,extra=[box((x,.5,s*.752),(.12,.1,.01),AMBER,.7) for s in (-1,1) for x in (-.8,-.2,.4)])
part('ship.mast',[tube([(0,0,0),(0,2.4,0)],[.05,.03],SAND),tube([(0,2.1,-.75),(0,2.1,.75)],.025,SAND),tube([(0,.55,-.85),(0,.55,.85)],.025,SAND),ball((0,2.43,0),.05,BRASS,.6,8)])
part('ship.sail',[cloth(lambda u,v:(.32*math.sin(pi*v)*math.sin(pi*(.12+.76*u))+.03,-1.5*v,(u-.5)*(1.4+.25*v)),8,8,CREAM,.1),cloth(lambda u,v:(.32*math.sin(pi*(.42+.16*v))*math.sin(pi*(.36+.28*u))+.07,-.62-.24*v,(u-.5)*.5),4,3,CORAL,.2)],sharp=80,ao=.3)
part('cannon',[lathe([(.001,-.02),(.09,0),(.095,.12),(.07,.42),(.085,.45),(.085,.5),(.05,.5),(.04,.44),(.001,.42)],BRASS,14).at((0,.16,-.12),(78,0,0)),box((0,.1,0),(.16,.09,.34),WALNUT)]+[ring(.055,.022,WALNUT,12,6).at((s*.1,.06,z),(0,90,0)) for s in (-1,1) for z in (-.1,.12)])
part('lamp',[q.at((0,-.35,0)) for q in [lathe([(.001,0),(.07,.01),(.08,.03),(.07,.04)],BRASS,8),lathe([(.06,.035),(.075,.12),(.06,.21)],AMBER,8,.9),lathe([(.085,.2),(.05,.26),(.015,.29),(.001,.3)],BRASS,8),ring(.03,.006,BRASS,10,4).at((0,.32,0))]],ao=.2)
part('tower',[lathe([(.62,0),(.56,.3),(.42,1.7),(.36,2.7),(.52,2.8),(.52,2.88),(.3,2.9)],CREAM,20),lathe([(.545,.62),(.475,1.12)],CORAL,20),lathe([(.445,1.62),(.4,2.1)],CORAL,20),lathe([(.42,3.36),(.24,3.62),(.03,3.72),(.001,3.8)],CORAL,20)]+[tube([(.32*math.sin(a),2.88,.32*math.cos(a)),(.32*math.sin(a),3.38,.32*math.cos(a))],.016,BRASS,5) for a in [i*pi/3 for i in range(6)]]+[box((0,.35,.57),(.26,.55,.06),WALNUT),box((0,1.35,.45),(.13,.2,.05),AMBER,.9)])
part('tower.lamp',[lathe([(.001,-.2),(.16,-.17),(.2,0),(.16,.17),(.001,.2)],AMBER,12,1.),lathe([(.12,-.1),(.22,.02),(.12,.12)],WHITE,8,1.).at((0,0,.13),(90,0,0))],ao=0)
part('heron.body',[ball((0,.95,0),(.17,.24,.2),DUSK),ball((0,.98,.08),(.12,.19,.14),WHITE),tube([(0,.85,-.12),(0,.7,-.35)],[.09,.03],DUSK)]+[tube([(s*.07,.78,0),(s*.08,.4,-.03),(s*.08,.02,.02)],[.028,.018,.018],AMBER) for s in (-1,1)]+[ball((s*.08,.015,.07),(.05,.015,.09),AMBER) for s in (-1,1)],melt=.02,tris=460)
part('heron.head',[tube([(0,1.1,.06),(0,1.28,.16),(0,1.44,.1),(0,1.56,.1)],[.075,.05,.042,.05],WHITE),ball((0,1.6,.12),(.075,.07,.09),WHITE),lathe([(.028,0),(.001,.3)],AMBER,8).at((0,1.59,.18),(90,0,0)),tube([(0,1.64,.05),(0,1.68,-.1),(0,1.64,-.22)],[.025,.016,.006],DUSK)],(0,1.1,.06),melt=.015,tris=420,extra=eyes(.055,1.62,.165,.015))
mirror('heron.arm',lambda s:[tube([(s*.14,1.06,0),(s*.3,1.0,.04),(s*.48,1.,.08)],[.05,.045,.03],DUSK),tube([(s*.44,1.,.08),(s*1.0,1.,.08)],.012,WALNUT,5),cloth(lambda u,v:(s*(.66+.33*u),1.0-.3*v,.08+.03*math.sin(5*u+2*v)),6,4,CORAL,.15),cloth(lambda u,v:(s*(.66+.33*u*(1-v)),1.0-.3*v,.088+.03*math.sin(5*u+2*v)),6,4,AMBER,.2)],(.14,1.06,0),ao=.4)
part('whale.body',[ball((0,.3,0),(.62,.5,1.15),DUSK),ball((0,.05,.35),(.52,.36,.8),SKY),tube([(0,.3,-.8),(0,.42,-1.4),(0,.8,-1.8)],[.4,.22,.1],DUSK),ball((-.66,.1,.2),(.3,.06,.18),DUSK,turn=(0,20,20)),ball((.66,.1,.2),(.3,.06,.18),DUSK,turn=(0,-20,-20))],melt=.06,tris=760,extra=eyes(.5,.38,.72,.055)+[ball((s*.18,.78,.2+.2*i),(.03,.015,.03),MINT,.7,6) for s in (-1,1) for i in range(-2,2)])
part('whale.jaw',[ball((0,0,.42),(.5,.12,.62),SKY),ball((0,.05,.42),(.4,.08,.5),ROSE)],melt=.05,tris=220)
part('whale.tail',[ball((-.3,0,-.08),(.36,.05,.18),DUSK,turn=(0,-25,0)),ball((.3,0,-.08),(.36,.05,.18),DUSK,turn=(0,25,0)),ball((0,0,0),(.12,.09,.16),DUSK)],melt=.03,tris=200)
part('serpent.head',[tube([(0,0,0),(0,.5,.05),(0,.9,.2),(0,1.05,.4)],[.2,.17,.16,.17],TEAL),ball((0,1.08,.55),(.17,.14,.26),TEAL),ball((0,1.0,.6),(.13,.08,.2),MINT),lathe([(.05,0),(.001,.2)],AMBER,7).at((-.09,1.2,.4),(-20,0,12)),lathe([(.05,0),(.001,.2)],AMBER,7).at((.09,1.2,.4),(-20,0,-12))],melt=.03,tris=520,extra=eyes(.12,1.15,.68,.035)+[ball((s*.05,1.1,.81),.014,INK,0,5) for s in (-1,1)])
part('serpent.hump',[tube([(0,-.3,-.62),(0,.12,-.45),(0,.42,0),(0,.12,.45),(0,-.3,.62)],[.16,.19,.21,.19,.16],TEAL)]+[lathe([(.09,0),(.001,.17)],AMBER,6).at((0,y,z),(-z*70,0,0)) for y,z in ((.6,0),(.5,.22),(.5,-.22))],melt=.035,tris=300,extra=[ball((s*.2,.38-abs(z)*.5,z),(.02,.04,.04),MINT,.8,6) for s in (-1,1) for z in (-.24,0,.24)])
part('jelly.bell',[lathe([(.001,.3),(.12,.28),(.24,.18),(.3,0),(.27,-.02),(.2,.08),(.001,.14)],LILAC,18,.45,9,.05)],sharp=70,ao=.4)
part('jelly.tail',[tube([(.13*math.sin(a),.02,.13*math.cos(a)),(.17*math.sin(a+.3),-.25,.17*math.cos(a+.3)),(.1*math.sin(a),-.5,.1*math.cos(a)),(.14*math.sin(a+.3),-.72,.14*math.cos(a+.3))],[.018,.014,.01,.004],MINT,5,.55) for a in [i*2*pi/6 for i in range(6)]],ao=0)
part('fish',[ball((0,0,0),(.05,.09,.16),AMBER,.55,10),slab([(-.02,0),(-.13,.09),(-.1,0),(-.13,-.09)],.015,CORAL,.5).at((0,0,-.13),(0,-90,0)),ball((.045,.02,.09),.016,INK,0,6),ball((-.045,.02,.09),.016,INK,0,6)],ao=.2)
# ---- Comet Mail
part('owl.body',[ball((0,.36,0),(.24,.34,.2),SAND),ball((0,.32,.08),(.18,.26,.15),CREAM),ball((-.09,.03,.09),(.06,.035,.09),AMBER),ball((.09,.03,.09),(.06,.035,.09),AMBER)],melt=.024,tris=420,extra=[box((.13,.3,.2),(.2,.17,.05),CORAL),box((.13,.35,.23),(.21,.05,.02),BRASS,.2),tube([(.2,.38,.17),(0,.6,.14),(-.2,.58,0)],.013,WALNUT,5)])
part('owl.head',[ball((0,.8,0),(.21,.18,.18),SAND),ball((-.085,.82,.12),(.1,.1,.06),CREAM),ball((.085,.82,.12),(.1,.1,.06),CREAM),lathe([(.05,0),(.001,.13)],SAND,6).at((-.14,.93,0),(0,0,18)),lathe([(.05,0),(.001,.13)],SAND,6).at((.14,.93,0),(0,0,-18))],(0,.66,0),melt=.02,tris=440,extra=eyes(.085,.825,.175,.04)+[lathe([(.03,0),(.001,.07)],AMBER,6).at((0,.79,.17),(115,0,0)),lathe([(.19,.95),(.2,.97),(.15,.975),(.14,1.05),(.001,1.07)],DUSK,14),ball((0,1.,.145),.022,BRASS,.5,6)])
mirror('owl.wing',lambda s:[ball((s*.25,.42,.0),(.05,.23,.13),WALNUT),ball((s*.27,.24,.03),(.035,.12,.08),SAND)],(.22,.6,0),melt=.018,tris=170)
part('stamp',[lathe([(.1,0),(.1,.05),(.03,.08),(.03,.2),(.05,.24),(.03,.28),(.001,.285)],WALNUT,12),lathe([(.1,-.012),(.1,0)],CORAL,12,.5)])
part('desk',[box((0,.5,0),(1.1,.07,.5),WALNUT),box((-.48,.25,0),(.07,.5,.44),SAND),box((.48,.25,0),(.07,.5,.44),SAND),box((0,.36,-.2),(.95,.2,.04),SAND)],bevel=.012)
part('envelope',[box((0,0,0),(.3,.2,.015),CREAM,.25),tube([(-.14,.09,.01),(0,-.01,.012),(.14,.09,.01)],.006,WALNUT,4),ball((0,-.01,.012),(.026,.026,.01),CORAL,.5,8)])
part('postbox',[lathe([(.22,0),(.22,.06),(.18,.08),(.18,.95),(.22,.98),(.2,1.05),(.12,1.12),(.001,1.15)],CORAL,16),box((0,.82,.17),(.2,.035,.03),INK),box((0,.6,.176),(.18,.14,.02),CREAM,.3)])
part('planet',[lathe([(max(1e-5,math.sin(pi*i/14)),-math.cos(pi*i/14)) for i in range(a,b+1)],c,24,.1) for a,b,c in ((0,3,TEAL),(3,5,MINT),(5,7,TEAL),(7,8,CREAM),(8,11,MINT),(11,14,TEAL))],sharp=60,ao=0)
part('planet.ring',[cloth(lambda u,v,a=a,b=b:((a+(b-a)*v)*math.cos(2*pi*u),0,(a+(b-a)*v)*math.sin(2*pi*u)),40,1,c,.25) for a,b,c in ((1.35,1.6,AMBER),(1.66,1.84,ROSE))],ao=0)
part('orb',[ball((0,0,0),(1,1,1),CREAM,.2,16)],ao=0)
part('cloud',[ball((0,.2,0),(.7,.28,.4),SKY),ball((-.4,.34,0),(.32,.27,.3),WHITE),ball((.05,.46,-.05),(.4,.34,.33),WHITE),ball((.46,.3,.04),(.3,.22,.27),SKY)],melt=.06,tris=330)
part('horn',[lathe([(.02,0),(.022,.5),(.035,.62),(.07,.72),(.15,.8),(.21,.83),(.2,.835),(.12,.79),(.03,.68),(.001,.6)],BRASS,18,.12).at((0,0,0),(90,0,0)),tube([(0,0,.05),(0,-.1,.1),(0,-.1,.35),(0,0,.42)],.018,BRASS,7,.1)]+[lathe([(.022,0),(.022,.1),(.03,.11),(.001,.12)],CREAM,8).at((0,.0,z)) for z in (.18,.24,.3)],sharp=50)
part('plank',[box((0,0,0),(1,1,1),WHITE,.0)],bevel=.03,ao=0)
part('rod',[tube([(0,0,0),(0,0,1)],1.,WHITE,6,.5)],ao=0)
part('rocket',[lathe([(.05,0),(.05,.26),(.07,.27),(.001,.4)],CORAL,10),tube([(.05,-.3,0),(.05,.2,0)],.009,SAND,4)])
part('signal',[tube([(0,0,0),(0,1.6,0)],.03,WALNUT,8),box((0,1.5,.03),(.16,.34,.06),STONE),ball((0,1.6,.06),.045,AMBER,.6,8),ball((0,1.42,.06),.045,MINT,.6,8)])
# ---- Everywhere
part('lamp.post',[tube([(0,0,0),(0,1.95,0)],.03,WALNUT,7),tube([(0,1.93,0),(.0,1.98,.12),(0,1.9,.2)],.016,BRASS,6),lathe([(.09,0),(.06,.08),(.03,.12)],WALNUT,8)])
part('arch',[tube([(-2.15,0,0),(-2.15,1.9,0)],.13,WALNUT,10),tube([(2.15,0,0),(2.15,1.9,0)],.13,WALNUT,10),tube([(2.15*math.cos(a),1.9+1.35*math.sin(a),0) for a in [pi*i/16 for i in range(17)]],.12,BRASS,8,.06),ring(.34,.05,BRASS,20,6,.2).at((0,3.3,.1)),star(.26,.11,8,.08,CREAM,.6).at((0,3.3,.12))]+[lathe([(.2,0),(.2,.1),(.14,.16)],STONE,10).at((s*2.15,0,0)) for s in (-1,1)])
part('curtain',[cloth(lambda u,v:(2.05*u,-3.0*v+ (1.2*math.sqrt(max(0,1-(1-u)**2))-1.2)*(1-v)*1.,.07*math.sin(u*34)*(.4+.6*v)),40,6,CORAL,.03),cloth(lambda u,v:(2.05*u,-2.82-.18*v,.012+.07*math.sin(u*34)),40,1,BRASS,.25)],(0,0,0),sharp=80,ao=0)
part('bulb',[ball((0,0,0),.05,AMBER,1.,8)],ao=0)
part('puff',[ball((0,.0,0),(.5,.4,.5),WHITE),ball((.3,.15,.1),(.32,.3,.32),WHITE),ball((-.3,.12,.05),(.34,.3,.3),WHITE)],melt=.07,tris=160,ao=.5)
part('halo.ring',[ring(1.,.09,WHITE,28,6,.5)],ao=0)
part('reed',[tube([(x,0,0),(x*1.4,.6*h,.02),(x*2.1,1.*h,.05)],[.012,.01,.004],MOSS,4) for x,h in ((-.12,.8),(-.05,1.1),(.03,.9),(.1,1.2),(.16,.7))]+[ball((-.09,.95,.04),(.022,.08,.022),WALNUT,0,6),ball((.18,1.05,.04),(.022,.08,.022),WALNUT,0,6)])
part('bank',[lathe([(1.,0),(.9,.1),(.6,.17),(.001,.2)],MOSS,12)],ao=0,sharp=80)
part('quay',[box((0,-.04,0),(1.,.16,1.),WALNUT)]+[box((-.4+.2*i,.05,0),(.18,.03,1.02),SAND) for i in range(5)]+[tube([(s*.42,-.5,.42),(s*.42,.24,.42)],.05,WALNUT,8) for s in (-1,1)],bevel=.008)
part('finial',[lathe([(.05,0),(.03,.06),(.08,.14),(.001,.26)],BRASS,10,.3)])
# ---- The Sleepless House
BONE=(.90,.86,.74); MIST=(.74,.86,.84); GLOOM=(.36,.33,.46); PUMPKIN=(.92,.52,.22); VELVET=(.46,.22,.34); EMBER=(1.,.72,.34)
part('pumpkin',[lathe([(.05,0),(.2,.02),(.3,.12),(.32,.24),(.26,.37),(.12,.43),(.02,.42)],PUMPKIN,30,.04,9,.07),tube([(0,.4,0),(.02,.5,.01),(.07,.55,.02)],[.035,.028,.03],SAGE,7)],sharp=70)
part('pumpkin.face',[slab([(-.16,.27),(-.06,.25),(-.1,.34)],.03,EMBER,1.).at((0,0,.3)),slab([(.16,.27),(.06,.25),(.1,.34)],.03,EMBER,1.).at((0,0,.3))],ao=0)
part('pumpkin.grin',[slab([(-.17,.03),(-.1,-.02),(-.05,.0),(0,-.04),(.05,.0),(.1,-.02),(.17,.03),(.09,-.075),(0,-.095),(-.09,-.075)],.03,EMBER,1.)],ao=0)
part('ghost.body',[lathe([(.001,.86),(.1,.84),(.17,.75),(.19,.6),(.22,.4),(.27,.2),(.33,.04),(.31,.0),(.24,.16),(.18,.4),(.001,.6)],MIST,28,.20,7,.09)],sharp=80,ao=.35,extra=[ball((s*.062,.68,.165),(.026,.04,.014),INK,0,8) for s in (-1,1)]+[ball((s*.105,.61,.155),(.026,.016,.012),ROSE,.25,7) for s in (-1,1)])
part('ghost.mouth',[ball((0,0,0),(.03,.034,.012),INK,0,9)],ao=0)
part('ghost.cap',[lathe([(.165,.76),(.175,.79),(.14,.87),(.08,.97),(.03,1.04)],DUSK,14,.1),tube([(0,1.02,0),(.05,1.1,0),(.14,1.1,.02),(.2,1.0,.04)],[.04,.034,.025,.015],DUSK,7,.1),ball((.21,.97,.04),.035,CREAM,.4,8),ring(.17,.022,CREAM,16,6,.2).at((0,.775,0),(90,0,0))],(0,.76,0))
mirror('ghost.arm',lambda s:[tube([(s*.17,.55,.02),(s*.27,.5,.1),(s*.33,.52,.2)],[.06,.055,.045],MIST,9,.2),ball((s*.34,.53,.23),.05,MIST,.2,9)],(.17,.55,.02),ao=.3)
part('boggle.head',[ball((0,0,0),(.3,.27,.26),GLOOM)]+[lathe([(.05,0),(.001,.17)],GLOOM,6).at((.24*math.cos(a),.2*math.sin(a),-.02),(0,0,math.degrees(a)-90)) for a in [.2+i*.46 for i in range(7)]]+[tube([(s*.14,.2,0),(s*.22,.36,0),(s*.16,.46,.03)],[.045,.035,.012],PLUM) for s in (-1,1)],melt=.026,tris=620,extra=[ball((0,-.04,.26),(.035,.028,.025),ROSE,.1,8)]+[lathe([(.018,0),(.001,.05)],WHITE,5,.2).at((x,-.115,.225),(180,0,0)) for x in (-.06,.07)])
part('boggle.eye',[ball((0,0,0),(.085,.095,.05),WHITE,.22,14)],ao=0)
part('boggle.pupil',[ball((0,0,0),(.032,.038,.02),INK,0,8)],ao=0)
part('boggle.lid',[ball((0,0,0),(.096,.104,.055),PLUM,.0,12)],ao=0)
part('frame',[box((0,.52,.03),(.98,.1,.1),BRASS),box((0,-.52,.03),(.98,.1,.1),BRASS),box((-.44,0,.03),(.1,1.14,.1),BRASS),box((.44,0,.03),(.1,1.14,.1),BRASS)]+[ball((x,y,.08),.075,AMBER,.12,9) for x in (-.44,.44) for y in (-.52,.52)]+[ring(.09,.02,BRASS,14,5,.1).at((0,.63,.03))],bevel=.02)
part('frame.back',[box((0,0,-.03),(.82,1.,.03),VELVET,.04)],ao=0)
part('bat.body',[ball((0,-.2,0),(.09,.15,.08),PLUM),ball((0,-.38,.02),(.09,.085,.08),PLUM),lathe([(.035,0),(.001,.1)],PLUM,6).at((-.055,-.44,.01),(180,0,10)),lathe([(.035,0),(.001,.1)],PLUM,6).at((.055,-.44,.01),(180,0,-10)),tube([(-.03,-.06,0),(-.03,.04,0)],.012,WALNUT),tube([(.03,-.06,0),(.03,.04,0)],.012,WALNUT)],melt=.016,tris=360,extra=[ball((s*.035,-.375,.095),(.017,.02,.012),EMBER,.9,7) for s in (-1,1)])
mirror('bat.wing',lambda s:[cloth(lambda u,v:(s*(.06+.62*u),-.08-.2*u*u-.27*v*(1-.35*u)+.05*abs(math.sin(u*pi*3))*v,.04*math.sin(pi*u)),12,3,LILAC,.1)]+[tube([(s*.06,-.08,.01),(s*.37,-.13,.05),(s*.68,-.28,.01)],[.016,.012,.006],WALNUT,5)],(.06,-.12,0),ao=0,sharp=80)
part('spider.body',[ball((0,0,-.12),(.26,.24,.28),VELVET),ball((0,-.03,.17),(.15,.14,.13),PLUM)],melt=.024,tris=420,extra=eyes(.06,.0,.29,.035)+[ball((s*.105,.055,.26),(.02,.02,.012),EMBER,.7,6) for s in (-1,1)]+[ring(.2,.02,AMBER,16,5,.15).at((0,.02,-.14),(0,0,0),(1,1,1))]+[tube([(-.03,-.09,.295),(0,-.105,.3),(.03,-.09,.295)],.007,INK,4)])
mirror('spider.leg',lambda s:[tube([(s*.12,0,0),(s*.38,.2,0),(s*.52,-.05,.02),(s*.56,-.28,.05)],[.03,.026,.02,.012],PLUM,7)],(.12,0,0),ao=.3)
part('needle',[tube([(0,-.1,0),(0,.36,0)],[.01,.006],BRASS,6,.15),ball((0,-.12,0),.024,CORAL,.3,7)])
part('knit',[cloth(lambda u,v:((u-.5)*(.34+.04*math.sin(9*v)),-.7*v,.025*math.sin(14*u)*(.3+v)),8,8,CORAL,.1),cloth(lambda u,v:((u-.5)*.35,-.18-.1*v,.03+.025*math.sin(14*u)*.5),8,2,CREAM,.15),cloth(lambda u,v:((u-.5)*.35,-.46-.1*v,.035+.025*math.sin(14*u)*.7),8,2,TEAL,.15)],sharp=80,ao=0)
part('cot',[box((0,.3,0),(.9,.16,1.5),CREAM),box((0,.2,0),(.98,.1,1.58),WALNUT),box((0,.6,-.78),(1.,.8,.07),WALNUT),box((0,.42,.78),(1.,.42,.07),WALNUT)]+[ball((x,h,z),.055,BRASS,.12,8) for x in (-.5,.5) for h,z in ((1.03,-.78),(.67,.78))]+[box((0,.42,-.55),(.62,.12,.3),WHITE,.05)],bevel=.02)
part('clock.case',[box((0,.1,0),(.62,.2,.42),WALNUT),box((0,.85,-.14),(.46,1.4,.06),WALNUT),box((-.21,.85,.0),(.05,1.4,.3),WALNUT),box((.21,.85,.0),(.05,1.4,.3),WALNUT),box((0,1.8,0),(.6,.6,.4),WALNUT),slab([(-.36,2.1),(.36,2.1),(.18,2.3),(0,2.42),(-.18,2.3)],.4,WALNUT),lathe([(.24,0),(.24,.02),(.001,.022)],CREAM,22,.3).at((0,1.8,.2),(90,0,0)),ring(.245,.022,BRASS,22,6,.12).at((0,1.8,.21))]+[ball((.19*math.sin(a),1.8+.19*math.cos(a),.225),.012,INK,0,5) for a in [i*pi/6 for i in range(12)]],bevel=.014)
part('clock.pendulum',[tube([(0,0,0),(0,-.95,0)],.012,BRASS,6),ball((0,-1.0,0),(.1,.1,.025),BRASS,.3,14)],ao=0)
part('clock.hand',[slab([(-.012,-.03),(.012,-.03),(.016,.1),(0,.17),(-.016,.1)],.01,INK)],ao=0)
part('trunk',[box((0,.03,0),(1.,.06,.66),WALNUT),box((0,.26,.31),(1.,.44,.05),TEAL),box((0,.26,-.31),(1.,.44,.05),TEAL),box((-.48,.26,0),(.05,.44,.62),TEAL),box((.48,.26,0),(.05,.44,.62),TEAL)]+[box((x,.26,.34),(.07,.46,.02),BRASS,.08) for x in (-.32,.32)]+[box((0,.4,.35),(.14,.12,.03),BRASS,.12)],bevel=.01)
part('trunk.lid',[lathe([(.33,-.5),(.33,.5)],TEAL,10,0,a0=-pi/2,a1=pi/2).at((0,.48,0),(0,0,90)).at((0,0,0)),box((0,.5,0),(1.02,.05,.68),BRASS,.05)],(0,.48,-.33),bevel=.0)
part('spring',[tube([(.09*math.cos(i*.7),i/44,.09*math.sin(i*.7)) for i in range(45)],.014,BRASS,5,.1)],ao=.2)
part('wardrobe',[box((0,.06,0),(1.3,.12,.62),WALNUT),box((0,1.1,-.28),(1.2,2.,.05),INK),box((-.6,1.1,0),(.07,2.,.56),WALNUT),box((.6,1.1,0),(.07,2.,.56),WALNUT),box((0,2.14,0),(1.36,.12,.68),WALNUT),slab([(-.6,2.2),(.6,2.2),(.3,2.4),(0,2.5),(-.3,2.4)],.08,WALNUT).at((0,0,.26)),star(.1,.04,6,.05,BRASS,.3).at((0,2.32,.31))],bevel=.014)
mirror('wardrobe.door',lambda s:[box((s*.29,1.1,.29),(.56,1.94,.05),PLUM),box((s*.29,1.55,.32),(.38,.74,.02),VELVET),box((s*.29,.62,.32),(.38,.7,.02),VELVET),ball((s*.07,1.1,.34),.032,BRASS,.3,8)],(.57,1.1,.29),bevel=.01)
part('fossil.skull',[ball((0,.1,.22),(.17,.14,.34),BONE),ball((0,.18,-.05),(.2,.18,.2),BONE)],melt=.026,tris=420,extra=[ball((s*.13,.2,.06),(.05,.06,.05),INK,0,9) for s in (-1,1)]+[ball((s*.14,.2,.08),.022,EMBER,.9,7) for s in (-1,1)]+[ball((s*.05,.18,.53),(.02,.015,.02),INK,0,6) for s in (-1,1)]+[lathe([(.022,0),(.001,.06)],WHITE,5,.1).at((s*.1,.01,.1+.09*i),(180,0,0)) for s in (-1,1) for i in range(5)])
part('fossil.jaw',[tube([(-.13,-.02,-.05),(-.11,-.05,.25),(0,-.04,.5),(.11,-.05,.25),(.13,-.02,-.05)],[.035,.032,.034,.032,.035],BONE,7)]+[lathe([(.018,0),(.001,.05)],WHITE,5,.1).at((s*.11,-.03,.12+.1*i)) for s in (-1,1) for i in range(3)],ao=.3)
part('fossil.vert',[ball((0,0,0),(.075,.07,.085),BONE,0,9),lathe([(.03,0),(.012,.16)],BONE,6).at((0,.04,-.01),(-14,0,0))],ao=.4)
part('fossil.rib',[tube([(0,0,0),(.24,-.02,0),(.4,-.2,.02),(.38,-.46,.05),(.22,-.62,.07)],[.034,.036,.034,.03,.018],BONE,8)],ao=.2)
part('fossil.leg',[tube([(0,0,0),(.06,-.34,.1),(0,-.68,-.02)],[.06,.042,.045],BONE,8),ball((0,0,0),.075,BONE,0,9),ball((.06,-.34,.1),.06,BONE,0,8)]+[tube([(0,-.68,-.02),(x,-.74,.18)],[.035,.012],BONE,6) for x in (-.09,0,.09)],ao=.3)
part('mallet',[tube([(0,0,0),(0,.5,0)],.013,WALNUT,6),ball((0,.53,0),(.055,.055,.055),CORAL,.2,9)])
part('window',[box((0,.42,-.03),(2.3,.84,.06),VELVET),box((0,.86,.02),(2.3,.07,.12),WALNUT),box((0,.06,.02),(2.3,.12,.1),WALNUT)]+[box((x,.45,.02),(.05,.7,.05),WALNUT) for x in (-1.1,-.55,0,.55,1.1)]+[tube([(s*.5,1.05,0),(s*.5,2.1,0)],.05,WALNUT,8) for s in (-1,1)]+[tube([(.5*math.cos(a),2.1+.55*math.sin(a),0) for a in [pi*i/10 for i in range(11)]],.05,WALNUT,8),box((0,1.03,.02),(1.14,.08,.14),WALNUT),box((0,1.85,0),(.04,1.6,.04),WALNUT),box((0,1.6,0),(1.,.04,.04),WALNUT)])
part('window.pane',[slab([(-.47,1.07),(.47,1.07),(.47,2.1),(.36,2.4),(.18,2.57),(0,2.62),(-.18,2.57),(-.36,2.4),(-.47,2.1)],.01,DUSK,.32)],ao=0)
part('candle',[lathe([(.09,0),(.1,.02),(.03,.04),(.025,.1),(.05,.12)],BRASS,10),lathe([(.032,.12),(.034,.32),(.028,.34),(.001,.33)],CREAM,9,.12)],ao=.4)
part('flame',[lathe([(.001,0),(.02,.025),(.016,.055),(.001,.1)],EMBER,8,1.)],ao=0)
part('deadtree',[tube([(0,0,0),(.05,.6,0),(-.06,1.2,.05),(.04,1.8,0)],[.14,.1,.075,.04],GLOOM),tube([(0,.95,.02),(.35,1.3,.1),(.55,1.75,.05)],[.06,.045,.015],GLOOM),tube([(-.04,1.2,.05),(-.4,1.5,0),(-.62,1.95,.1)],[.055,.04,.012],GLOOM),tube([(.35,1.3,.1),(.65,1.4,.2)],[.035,.01],GLOOM),tube([(-.4,1.5,0),(-.72,1.55,-.08)],[.03,.01],GLOOM),tube([(.02,1.7,0),(.2,2.15,-.05)],[.04,.01],GLOOM)],melt=.035,tris=420)
part('fence',[tube([(x,0,0),(x,h,0)],.018,GLOOM,5) for x,h in ((-.6,.8),(-.36,.9),(-.12,1.),(.12,1.),(.36,.9),(.6,.8))]+[lathe([(.035,0),(.001,.1)],BRASS,5,.1).at((x,h,0)) for x,h in ((-.6,.8),(-.36,.9),(-.12,1.),(.12,1.),(.36,.9),(.6,.8))]+[tube([(-.7,y,0),(.7,y,0)],.014,GLOOM,5) for y in (.25,.68)])
# ---- The Midwinter Workshop
SNOW=(.90,.93,.96); ICE=(.66,.82,.93); PINE=(.24,.42,.33); BERRY=(.80,.28,.30); GINGER=(.72,.46,.26); GOLD=(.92,.74,.36); JADE=(.36,.66,.52); LACQUER=(.78,.24,.22); MARI=(.96,.62,.20); SEA=(.28,.48,.58); BARK=(.42,.36,.32); NEON=(.40,.92,.90); HOT=(.96,.42,.72); LIME=(.68,.94,.42)
part('drift',[lathe([(1.,0),(.92,.1),(.62,.18),(.001,.22)],SNOW,14,.07)],ao=0,sharp=80)
part('snow.body',[ball((0,.26,0),(.3,.27,.28),SNOW,.08),ball((0,.62,0),(.21,.2,.2),SNOW,.08)],melt=.03,tris=420,extra=[ring(.16,.055,BERRY,16,7,.06).at((0,.78,0),(90,0,0)),box((.1,.62,.2),(.09,.28,.035),BERRY,.06,(0,0,-8))]+[ball((0,y,z),.026,INK,0,7) for y,z in ((.68,.2),(.58,.21),(.34,.285))])
part('snow.head',[ball((0,.95,0),(.18,.17,.17),SNOW,.08)],(0,.8,0),melt=.02,tris=260,extra=eyes(.06,.99,.155,.02)+[lathe([(.026,0),(.001,.15)],MARI,7,.1).at((0,.945,.15),(88,0,0)),lathe([(.185,1.03),(.19,1.08),(.13,1.18),(.05,1.24),(.001,1.25)],TEAL,14),ring(.18,.032,CREAM,16,6).at((0,1.05,0),(90,0,0)),ball((0,1.28,0),.05,CREAM,.1,8)])
part('snow.mouth',[ball((0,0,0),(.03,.03,.012),(.3,.1,.12),0,9)],ao=0)
mirror('snow.arm',lambda s:[tube([(s*.19,.66,0),(s*.36,.72,.06),(s*.46,.84,.1)],[.02,.016,.012],WALNUT,6),tube([(s*.4,.76,.075),(s*.47,.74,.12)],.009,WALNUT,5),ball((s*.47,.86,.1),.05,BERRY,0,8)],(.19,.66,0))
part('guard.body',[box((0,.55,0),(.3,.34,.2),BERRY),box((0,.42,0),(.31,.05,.21),INK),box((0,.42,.108),(.06,.05,.01),GOLD,.2),box((-.075,.2,0),(.12,.36,.15),CREAM),box((.075,.2,0),(.12,.36,.15),CREAM),box((-.075,.035,.03),(.13,.07,.21),INK),box((.075,.035,.03),(.13,.07,.21),INK)]+[ball((x,y,.105),.017,GOLD,.3,6) for x in (-.06,.06) for y in (.5,.58,.66)]+[ball((s*.17,.7,0),(.06,.035,.08),GOLD,.15,8) for s in (-1,1)],bevel=.015)
part('guard.head',[lathe([(.1,.74),(.115,.8),(.115,.94),(.1,.98)],PEACH,14),lathe([(.125,.96),(.12,1.0),(.13,1.3),(.09,1.36),(.001,1.37)],INK,14),ring(.124,.014,GOLD,16,5,.2).at((0,.98,0),(90,0,0)),box((0,.79,.1),(.13,.05,.03),WHITE),tube([(-.09,.865,.105),(0,.845,.13),(.09,.865,.105)],.016,WALNUT,5)]+eyes(.045,.92,.105,.017)+[ball((s*.07,.875,.095),.022,CORAL,.15,7) for s in (-1,1)],(0,.74,0))
part('guard.jaw',[box((0,0,0),(.1,.07,.05),PEACH),box((0,-.055,.01),(.06,.06,.03),WHITE)],bevel=.008)
mirror('guard.arm',lambda s:[tube([(s*.18,.67,0),(s*.24,.54,.06),(s*.16,.46,.2)],[.05,.044,.036],BERRY,8),ball((s*.15,.455,.22),.04,WHITE,0,8),tube([(s*.15,.46,.22),(s*.04,.5,.36)],.01,WALNUT,5),ball((s*.035,.502,.37),.022,CREAM,.1,7)],(.18,.67,0))
part('snare',[lathe([(.17,-.1),(.17,.1)],TEAL,18),ring(.172,.016,GOLD,18,5,.15).at((0,.1,0),(90,0,0)),ring(.172,.016,GOLD,18,5,.15).at((0,-.1,0),(90,0,0)),lathe([(.16,.1),(.001,.102)],CREAM,18,.15)])
part('icing',[tube([(-.5,1.02,.29),(0,1.57,.29),(.5,1.02,.29)],.035,SNOW,7,.12)]+[ball((x,.99-.03*(i%2),.29),(.05,.06+.03*(i%2),.03),SNOW,.12,7) for i,x in enumerate([-.46+.115*j for j in range(9)])]+[ball((x,y,.265),.04,c,.2,8) for x,y,c in ((-.3,.2,BERRY),(.3,.2,JADE),(-.3,.9,GOLD),(.3,.9,BERRY),(0,1.25,JADE))]+[tube([(s*.44,.05,.3),(s*.44,.95,.3)],.03,BERRY if s>0 else SNOW,7,.1) for s in (-1,1)])
part('pine',[tube([(0,0,0),(0,.4,0)],.09,WALNUT,8)]+[lathe([(.02,y+h),(r*.55,y+h*.42),(r,y),(r*.86,y-.02),(.05,y+.1)],PINE,16,0,8,.06) for r,y,h in ((.72,.35,.75),(.56,.78,.68),(.4,1.18,.6),(.24,1.55,.5))],sharp=50,extra=[lathe([(.02,y+h+.01),(r*.5,y+h*.5)],SNOW,12,.1,8,.06) for r,y,h in ((.72,.35,.75),(.56,.78,.68),(.4,1.18,.6),(.24,1.55,.5))])
part('bauble',[ball((0,-.1,0),.1,WHITE,.25,12),lathe([(.03,-.02),(.03,.02),(.001,.03)],GOLD,8,.2)],ao=.2)
part('gift',[box((0,.2,0),(.5,.4,.5),WHITE),box((0,.2,.252),(.09,.4,.01),GOLD,.15),box((.252,.2,0),(.01,.4,.09),GOLD,.15),box((-.252,.2,0),(.01,.4,.09),GOLD,.15)],bevel=.012)
part('gift.lid',[box((0,.44,0),(.55,.1,.55),WHITE),box((0,.44,0),(.56,.105,.1),GOLD,.15),box((0,.44,0),(.1,.105,.56),GOLD,.15),ring(.075,.025,GOLD,12,6,.2).at((.08,.54,0),(0,0,30)),ring(.075,.025,GOLD,12,6,.2).at((-.08,.54,0),(0,0,-30))],(0,.4,-.27),bevel=.01)
part('penguin.body',[ball((0,.32,0),(.21,.32,.19),DUSK),ball((0,.28,.07),(.15,.25,.14),SNOW),ball((0,.66,.02),(.15,.14,.14),DUSK),ball((0,.65,.08),(.1,.09,.08),SNOW)],melt=.022,tris=460,extra=eyes(.05,.69,.145,.018)+[lathe([(.03,0),(.001,.08)],MARI,7).at((0,.64,.15),(95,0,0)),ball((-.08,.02,.08),(.07,.025,.1),MARI,0,8),ball((.08,.02,.08),(.07,.025,.1),MARI,0,8),ring(.125,.035,BERRY,14,6,.05).at((0,.53,.02),(90,0,0))])
mirror('penguin.wing',lambda s:[ball((s*.23,.38,0),(.035,.19,.09),DUSK,0,9,(0,0,s*14))],(.19,.52,0))
part('cane',[tube([(0,.13*i,0) for i in range(8)]+[(.05,1.0,0),(.16,1.08,0),(.27,1.02,0),(.3,.9,0)],.05,SNOW,8,.08)]+[ring(.05,.017,BERRY,10,5,.1).at((0,.08+.13*i,0),(70,0,0)) for i in range(7)])
# ---- The Lantern River
part('silk',[lathe([(.06,-.02),(.16,-.05),(.24,-.16),(.255,-.27),(.24,-.38),(.16,-.49),(.06,-.52)],LACQUER,20,.35,10,.035),lathe([(.075,.02),(.08,-.03)],GOLD,10,.2),lathe([(.08,-.51),(.075,-.56)],GOLD,10,.2)]+[tube([(x,-.56,z),(x*1.2,-.8,z*1.2)],.008,GOLD,4,.2) for x,z in ((0,0),(.03,.02),(-.03,.02),(0,-.035))],sharp=70,ao=.2)
part('panda.body',[ball((0,.36,0),(.27,.33,.23),CREAM),ball((0,.55,0),(.25,.13,.21),INK),ball((-.14,.07,.14),(.1,.09,.14),INK),ball((.14,.07,.14),(.1,.09,.14),INK)],melt=.026,tris=440,extra=[box((0,.36,.23),(.09,.13,.02),LACQUER,.05),ball((0,.36,.245),.02,GOLD,.3,7)])
part('panda.head',[ball((0,.86,.02),(.23,.2,.19),CREAM),ball((-.17,1.02,-.01),.07,INK),ball((.17,1.02,-.01),.07,INK),ball((-.085,.88,.17),(.055,.07,.04),INK),ball((.085,.88,.17),(.055,.07,.04),INK),ball((0,.8,.18),(.08,.06,.05),CREAM)],(0,.68,0),melt=.018,tris=520,extra=[ball((0,.825,.232),(.026,.018,.016),INK,0,8)]+[ball((s*.08,.89,.212),(.017,.02,.01),WHITE,.7,7) for s in (-1,1)])
mirror('panda.arm',lambda s:[tube([(s*.21,.58,0),(s*.32,.5,.12),(s*.22,.48,.28)],[.075,.068,.055],INK,9),tube([(s*.22,.48,.28),(s*.1,.58,.46)],.013,SAND,6),ball((s*.09,.588,.475),.035,LACQUER,.1,8)],(.21,.58,0))
part('bigdrum',[lathe([(.3,-.3),(.42,-.15),(.45,0),(.42,.15),(.3,.3)],LACQUER,22).at((0,.55,0),(68,0,0)),lathe([(.3,0),(.001,.004)],CREAM,22,.14).at((0,.55+.3*.375,.3*.927),(68,0,0)),tube([(-.42,0,.1),(-.35,.55,0)],.04,WALNUT),tube([(.42,0,.1),(.35,.55,0)],.04,WALNUT)]+[ball((.31*math.cos(a),.55+.112+.31*math.sin(a)*.927,.278-.31*math.sin(a)*.375),.02,GOLD,.3,6) for a in [i*pi/8 for i in range(16)]])
part('petal',[cloth(lambda u,v:((u-.5)*.3*math.sin(pi*min(1,v*.92+.06)),.42*v,.1*math.sin(pi*v*.9)-.22*(u-.5)**2),5,6,ROSE,.22)],ao=0,sharp=80)
part('lotus.heart',[lathe([(.05,0),(.09,.06),(.085,.1),(.001,.11)],GOLD,12,.4)]+[ball((.05*math.cos(a),.11,.05*math.sin(a)),.012,MARI,.5,5) for a in [i*pi/3 for i in range(6)]],ao=0)
part('lilypad',[lathe([(.5,0),(.49,.02),(.001,.03)],JADE,18,.03,a0=.25,a1=2*pi-.25)],ao=0)
part('drake.head',[ball((0,0,.1),(.24,.2,.3),JADE),ball((0,-.03,.42),(.17,.12,.2),JADE),ball((0,.06,.58),(.12,.07,.07),GOLD)],melt=.03,tris=520,extra=eyes(.13,.13,.36,.05)+[tube([(s*.1,.15,.02),(s*.16,.36,-.1),(s*.1,.48,-.22)],[.035,.025,.01],GOLD,6,.12) for s in (-1,1)]+[tube([(s*.12,.0,.55),(s*.32,.06,.6),(s*.46,-.08,.5)],[.018,.013,.005],GOLD,5,.2) for s in (-1,1)]+[lathe([(.05,0),(.001,.2)],LACQUER,6,.1).at((.2*math.cos(a),.2*math.sin(a),-.12),(-60*math.sin(a),0,math.degrees(a)-90)) for a in [i*pi/5 for i in range(-1,7)]])
part('drake.jaw',[ball((0,0,.2),(.14,.05,.22),JADE),ball((0,.035,.2),(.1,.03,.17),LACQUER)],melt=.02,tris=180)
part('drake.seg',[lathe([(.17,-.2),(.22,-.05),(.22,.05),(.17,.2)],JADE,14).at((0,0,0),(90,0,0)),ring(.215,.03,GOLD,16,5,.15),slab([(-.02,.2),(.0,.4),(.1,.2)],.05,LACQUER,.1).at((0,0,0),(0,90,0))])
part('pagoda',[lathe([(.95,.0),(.95,.12),(.8,.14)],STONE,8)]+[q for i,(r,y) in enumerate(((.62,.14),(.5,1.02),(.38,1.8),(.26,2.48))) for q in (lathe([(r,y),(r*.96,y+.52)],CREAM,8,.03),lathe([(r*1.62,y+.5),(r*1.15,y+.62),(r*.75,y+.86),(r*.7,y+.88)],LACQUER,8,.03),ring(r*1.6,.022,GOLD,8,5,.2).at((0,y+.5,0),(90,22.5,0)))]+[lathe([(.09,3.3),(.05,3.45),(.08,3.55),(.001,3.95)],GOLD,8,.25)]+[box((.0,y+.26,r*.93),(r*.5,.3,.02),AMBER,.85) for r,y in ((.62,.14),(.5,1.02),(.38,1.8))],sharp=30)
part('kite',[slab([(0,.5),(.2,.28),(.62,.34),(.26,.06),(.1,-.12),(.26,-.5),(0,-.28),(-.26,-.5),(-.1,-.12),(-.26,.06),(-.62,.34),(-.2,.28)],.012,WHITE,.18),ball((-.06,.36,.01),.03,INK,0,6),ball((.06,.36,.01),.03,INK,0,6),box((0,.05,.01),(.05,.3,.01),GOLD,.2)],ao=0)
part('moonrabbit',[ball((0,.24,0),(.17,.23,.17),SNOW,.1),ball((0,.54,.03),(.13,.12,.12),SNOW,.1),ball((-.06,.76,-.01),(.035,.15,.03),SNOW,.1),ball((.06,.76,-.01),(.035,.15,.03),SNOW,.1),ball((-.09,.04,.1),(.06,.04,.1),SNOW,.1),ball((.09,.04,.1),(.06,.04,.1),SNOW,.1)],melt=.02,tris=420,extra=eyes(.045,.57,.13,.018)+[ball((0,.53,.145),(.015,.011,.01),CORAL,.1,6)])
part('pestle',[tube([(0,-.3,0),(0,.32,0)],.028,WALNUT,7),lathe([(.06,-.32),(.07,-.2),(.04,-.14)],WALNUT,9),lathe([(.06,.18),(.07,.28),(.05,.34)],WALNUT,9)])
part('mortar',[lathe([(.1,0),(.13,.05),(.2,.26),(.17,.26),(.1,.1),(.001,.09)],STONE,14)])
part('bamboo',[tube([(x,0,z),(x+.03,h*.5,z),(x+.1,h,z)],[.035,.03,.022],SAGE,7) for x,z,h in ((-.16,0,2.3),(.02,.1,2.7),(.2,-.06,2.1))]+[cloth(lambda u,v,x=x,y=y,a=a:(x+math.cos(a)*v*.42,y+.1*v-.22*v*v,math.sin(a)*v*.42+(u-.5)*.07*math.sin(pi*(v*.95+.03))),2,4,MOSS) for x,y,a in ((-.1,1.5,.3),(-.08,1.9,2.6),(.08,2.2,-.5),(.1,1.7,3.4),(.12,2.6,1.2),(.27,1.6,.1),(.29,2.0,2.2))])
part('arcbridge',[tube([(-1.9+3.8*i/12,.05+1.55*math.sin(pi*i/12),z) for i in range(13)],.07,LACQUER,7,.04) for z in (-.35,.35)]+[tube([(-1.9+3.8*i/12,.42+1.55*math.sin(pi*i/12),z) for i in range(13)],.035,LACQUER,6,.04) for z in (-.38,.38)]+[box((-1.9+3.8*i/12,.1+1.55*math.sin(pi*i/12),0),(.3,.05,.72),SAND,0,(0,0,math.degrees(math.atan2(1.55*pi/12*math.cos(pi*i/12),3.8/12)))) for i in range(13)]+[ball((-1.9+3.8*i/12,.47+1.55*math.sin(pi*i/12),z),.05,GOLD,.25,7) for i in (0,3,6,9,12) for z in (-.38,.38)])
# ---- The Marigold Canal
part('cactus',[lathe([(.14,0),(.17,.2),(.17,1.1),(.12,1.28),(.001,1.34)],JADE,20,.02,10,.07),tube([(.12,.5,0),(.4,.55,0),(.44,.72,0),(.44,1.0,0)],[.08,.085,.085,.07],JADE,9),tube([(-.12,.7,0),(-.34,.74,0),(-.38,.88,0),(-.38,1.12,0)],[.07,.075,.075,.06],JADE,9)]+[ball(p,.055,HOT,.25,8) for p in ((0,1.36,0),(.44,1.05,0),(-.38,1.17,0))],sharp=70)
part('picado',[q for j in range(3) for i in range(4) for q in ([slab([(-.4+.2*i+.02,-.2*j-.02),(-.4+.2*i+.18,-.2*j-.02),(-.4+.2*i+.18,-.2*j-.18),(-.4+.2*i+.1,-.2*j-.1 if (i+j)%2 else -.2*j-.18),(-.4+.2*i+.02,-.2*j-.18)],.006,WHITE,.2)])]+[box((0,-.01,0),(.84,.03,.008),WHITE,.2),box((0,-.2,0),(.84,.02,.008),WHITE,.2),box((0,-.4,0),(.84,.02,.008),WHITE,.2)]+[slab([(-.4+.2*i,-.6),(-.2+.2*i,-.6),(-.3+.2*i,-.72)],.006,WHITE,.2) for i in range(4)]+[box((x,-.31,0),(.02,.6,.008),WHITE,.2) for x in (-.41,-.2,0,.2,.41)],ao=0)
part('marigold',[lathe([(.04,.075),(.1,.06),(.075,.03)],GOLD,14,.2,7,.16),lathe([(.05,.035),(.135,.025),(.1,-.01)],MARI,14,.18,7,.16),lathe([(.06,0),(.165,-.02),(.05,-.06)],MARI,14,.14,7,.16)],ao=.5,sharp=80)
part('pinata',[ball((0,0,0),.2,HOT,.1,14)]+[lathe([(.13,.12),(.001,.52)],c,10,.12).at((0,0,0),(0,0,i*360/7)) for i,c in enumerate((MARI,TEAL,HOT,GOLD,LILAC,LIME,CORAL))]+[tube([(.52*math.sin(-i*2*pi/7)*1.0,.52*math.cos(i*2*pi/7),0),(.6*math.sin(-i*2*pi/7),.52*math.cos(i*2*pi/7)-.16,0)],.014,WHITE,4,.2) for i in range(7)],ao=.4)
part('dillo.body',[ball((0,.3,-.03),(.24,.28,.22),SAND),ball((0,.28,.08),(.17,.22,.15),CREAM)]+[ring(.235-.012*abs(i-1.5),.03,GINGER,16,6).at((0,.16+.1*i,-.05),(80,0,0)) for i in range(4)]+[ball((s*.1,.03,.1),(.07,.04,.11),SAND) for s in (-1,1)]+[tube([(0,.1,-.2),(.08,.05,-.42),(.02,.06,-.6)],[.07,.04,.012],SAND)],melt=.022,tris=560)
part('dillo.head',[ball((0,.68,.04),(.13,.12,.14),SAND),ball((0,.64,.19),(.06,.05,.09),CREAM),ball((-.09,.8,0),(.035,.075,.025),ROSE),ball((.09,.8,0),(.035,.075,.025),ROSE)],(0,.56,0),melt=.016,tris=360,extra=eyes(.06,.7,.155,.018)+[ball((0,.65,.275),.022,INK,0,7),lathe([(.34,.79),(.33,.81),(.13,.8),(.12,.92),(.06,.96),(.001,.96)],GOLD,20,.05),ring(.33,.016,BERRY,20,5,.1).at((0,.805,0),(90,0,0))])
mirror('dillo.arm',lambda s:[tube([(s*.18,.48,.02),(s*.28,.4,.14),(s*.14,.34,.27)],[.05,.045,.038],SAND,8)],(.18,.48,.02))
part('bajo',[lathe([(.17,-.05),(.18,0),(.17,.05)],WALNUT,18).at((-.06,.28,.26),(90,0,0)),lathe([(.13,-.05),(.135,0),(.13,.05)],WALNUT,18).at((.1,.34,.26),(90,0,0)),lathe([(.05,0),(.001,.002)],INK,12).at((.04,.32,.315),(90,0,0)),tube([(.18,.38,.29),(.52,.55,.27)],.022,GINGER,6)]+[tube([(-.12,.265+.014*i,.318),(.5,.545+.01*i,.3)],.003,CREAM,3,.3) for i in range(3)])
part('ajolote',[ball((0,0,0),(.2,.16,.16),ROSE,.12),ball((0,-.1,-.12),(.13,.12,.2),ROSE,.1)],melt=.022,tris=360,extra=[ball((s*.12,.05,.12),(.022,.026,.018),INK,0,7) for s in (-1,1)]+[tube([(s*.16,.06+.05*j,-.02),(s*.3,.1+.1*j,-.05),(s*.36,.08+.14*j,-.06)],[.026,.022,.01],HOT,6,.2) for s in (-1,1) for j in (-1,0,1)])
part('skirt',[lathe([(.09,.0),(.12,-.05),(.3,-.26),(.52,-.42),(.6,-.46)],WHITE,30,.1,10,.12),lathe([(.6,-.46),(.63,-.49)],GOLD,30,.2,10,.12),lathe([(.42,-.35),(.45,-.375)],TEAL,30,.15,10,.12)],sharp=80,ao=.3)
part('dancer',[ball((0,.62,0),(.12,.17,.1),WHITE),ball((0,.9,.02),(.13,.12,.12),MARI),ball((0,.86,.1),(.07,.05,.06),CREAM),lathe([(.045,0),(.001,.1)],MARI,6).at((-.08,.98,0),(0,0,12)),lathe([(.045,0),(.001,.1)],MARI,6).at((.08,.98,0),(0,0,-12)),tube([(-.05,.45,0),(-.06,.04,.02)],.035,MARI),tube([(.05,.45,0),(.06,.04,.02)],.035,MARI)],melt=.018,tris=520,extra=eyes(.05,.92,.13,.017)+[ball((0,.88,.155),.013,INK,0,6),ball((.1,1.0,.05),.05,HOT,.25,8)])
mirror('dancer.arm',lambda s:[tube([(s*.1,.74,0),(s*.26,.72,.05),(s*.36,.58,.08)],[.035,.03,.026],MARI,7)],(.1,.74,0))
part('colibri',[ball((0,0,0),(.05,.06,.1),TEAL,.2,9),ball((0,.05,.1),.045,JADE,.2,8),tube([(0,.05,.13),(0,.045,.27)],[.008,.003],INK,5),slab([(-.05,0),(.05,0),(.03,-.13),(0,-.1),(-.03,-.13)],.012,JADE,.2).at((0,0,-.08),(65,0,0)),ball((.03,.06,.125),.01,INK,0,5),ball((-.03,.06,.125),.01,INK,0,5)],ao=.2)
part('adobe',[box((0,.5,0),(1.,1.,.6),GINGER),box((0,1.03,0),(1.08,.09,.68),CREAM),box((0,.32,.305),(.28,.64,.02),TEAL),box((.32,.62,.305),(.2,.24,.02),AMBER,.8),box((-.32,.62,.305),(.2,.24,.02),AMBER,.8)]+[tube([(x,.9,.28),(x,.9,.42)],.03,WALNUT,6) for x in (-.4,-.13,.13,.4)],bevel=.03)
# ---- The Fjord of Small Trolls
part('troll.body',[ball((0,.36,0),(.33,.34,.28),MOSS),ball((0,.3,.12),(.22,.24,.18),BARK),ball((-.15,.05,.1),(.13,.07,.17),BARK),ball((.15,.05,.1),(.13,.07,.17),BARK),tube([(0,.14,-.24),(.1,.12,-.42),(.24,.2,-.5)],[.05,.03,.02],BARK)],melt=.03,tris=460,extra=[ball((.25,.18,-.51),.05,SAGE,.05,7)])
part('troll.head',[ball((0,.86,.02),(.27,.23,.22),BARK),ball((0,.82,.27),(.08,.09,.13),ROSE),ball((-.29,.9,0),(.09,.12,.04),BARK),ball((.29,.9,0),(.09,.12,.04),BARK),ball((0,1.03,-.03),(.24,.11,.2),MOSS)],(0,.64,0),melt=.022,tris=560,extra=eyes(.11,.93,.205,.034)+[tube([(-.08,.7,.215),(0,.675,.225),(.08,.7,.215)],.012,INK,5),lathe([(.12,1.1),(.001,1.42)],PINE,8),tube([(.03,1.05,0),(.03,1.14,0)],.02,WALNUT,5),ball((-.13,1.1,.06),(.03,.025,.03),BERRY,.2,6)])
mirror('troll.arm',lambda s:[tube([(s*.28,.5,0),(s*.44,.34,.08),(s*.4,.2,.2)],[.085,.075,.07],MOSS,8),ball((s*.39,.17,.23),(.1,.09,.1),BARK,0,9)],(.28,.5,0),melt=.024,tris=180)
part('puffin.body',[ball((0,.26,0),(.17,.25,.16),INK),ball((0,.24,.06),(.12,.2,.12),SNOW),ball((0,.54,.02),(.12,.12,.12),INK),ball((-.06,.55,.07),(.06,.075,.06),SNOW),ball((.06,.55,.07),(.06,.075,.06),SNOW)],melt=.018,tris=460,extra=eyes(.065,.57,.125,.016)+[ball((s*.07,.02,.07),(.05,.02,.08),MARI,0,7) for s in (-1,1)])
part('puffin.beak',[lathe([(.065,0),(.055,.06),(.001,.16)],MARI,9,.08).at((0,0,0),(90,0,0)),ring(.058,.012,DUSK,12,5).at((0,0,.045)),ring(.066,.012,CREAM,12,5).at((0,0,.01))],ao=.2)
mirror('puffin.wing',lambda s:[ball((s*.18,.3,-.01),(.028,.16,.08),INK,0,8,(0,0,s*12))],(.15,.42,0))
part('elk.body',[ball((0,.85,-.1),(.26,.27,.46),GINGER),ball((0,.98,.24),(.2,.24,.22),GINGER)]+[tube([(s*.14,.7,z),(s*.15,.35,z+.02),(s*.15,.03,z)],[.075,.045,.05],BARK) for s in (-1,1) for z in (-.38,.2)],melt=.035,tris=560)
part('elk.head',[ball((0,1.3,.42),(.13,.15,.16),GINGER),ball((0,1.18,.62),(.11,.12,.17),GINGER),ball((0,1.13,.75),(.1,.1,.09),SAND),tube([(0,1.1,.3),(0,1.25,.38)],[.15,.13],GINGER)],(0,1.1,.28),melt=.024,tris=420,extra=eyes(.095,1.34,.53,.022)+[slab([(0,0),(.12,.1),(.2,.32),(.28,.14),(.36,.38),(.44,.16),(.56,.3),(.5,.02),(.3,-.08),(.1,-.06)],.04,CREAM,.05).at((.08,1.4,.38)),slab([(0,0),(-.1,-.06),(-.3,-.08),(-.5,.02),(-.56,.3),(-.44,.16),(-.36,.38),(-.28,.14),(-.2,.32),(-.12,.1)],.04,CREAM,.05).at((-.08,1.4,.38))])
part('lur',[tube([(0,0,0),(0,.05,.4),(0,.16,.8),(0,.34,1.15)],[.016,.022,.034,.075],SAND,10),ring(.075,.012,BERRY,12,5,.1).at((0,.34,1.15),(-28,0,0))]+[ring(.024+.004*i,.007,BERRY,10,5).at((0,.03+.05*i,.25+.22*i),(-10,0,0)) for i in range(3)])
part('hare.body',[ball((0,.32,0),(.15,.27,.14),SAND),ball((0,.3,.05),(.1,.2,.1),CREAM),ball((-.08,.03,.08),(.06,.035,.13),SAND),ball((.08,.03,.08),(.06,.035,.13),SAND)],melt=.02,tris=360,extra=[ring(.12,.03,BERRY,14,6).at((0,.55,0),(90,0,0)),box((0,.36,.145),(.16,.2,.02),BERRY,.03)])
part('hare.head',[ball((0,.72,.01),(.12,.12,.12),SAND),ball((0,.68,.1),(.06,.045,.05),CREAM),ball((-.05,.95,-.02),(.032,.17,.025),SAND),ball((.06,.94,-.02),(.032,.16,.025),SAND)],(0,.58,0),melt=.015,tris=380,extra=eyes(.05,.75,.105,.017)+[ball((0,.7,.145),.014,CORAL,.1,6)])
mirror('hare.arm',lambda s:[tube([(s*.12,.5,0),(s*.24,.46,.08),(s*.18 if s>0 else s*.12,.54,.2)],[.035,.032,.028],SAND,7)],(.12,.5,0))
part('fiddle',[lathe([(.075,-.018),(.078,0),(.075,.018)],WALNUT,14).at((.05,0,0),(90,0,0)),lathe([(.06,-.018),(.063,0),(.06,.018)],WALNUT,14).at((.15,0,0),(90,0,0)),box((.33,0,.01),(.26,.025,.02),INK),box((.1,0,.024),(.16,.01,.01),CREAM,.2)])
part('bow',[tube([(-.3,0,0),(.3,0,0)],.007,WALNUT,5),tube([(-.3,0,0),(-.28,-.025,0),(.28,-.025,0),(.3,0,0)],.004,CREAM,3,.2)])
part('stave',[box((0,.14,0),(1.5,.28,1.2),STONE),box((0,.72,0),(1.15,.9,.9),BARK),slab([(-.82,0),(.82,0),(0,.72)],1.15,WALNUT).at((0,1.12,0)),box((0,1.75,0),(.6,.5,.55),BARK),slab([(-.5,0),(.5,0),(0,.52)],.75,WALNUT).at((0,1.95,0)),box((0,2.4,0),(.26,.3,.26),BARK),lathe([(.26,2.52),(.13,2.75),(.001,3.35)],WALNUT,8),box((0,.6,.46),(.3,.62,.02),GINGER),box((-.4,.75,.46),(.15,.3,.02),AMBER,.8),box((.4,.75,.46),(.15,.3,.02),AMBER,.8)]+[tube([(s*.8,1.1,z),(s*.92,1.32,z*1.05),(s*.84,1.5,z*1.08)],[.03,.024,.01],GOLD,6,.15) for s in (-1,1) for z in (-.55,.55)]+[tube([(s*.5,1.95,z),(s*.6,2.12,z)],[.024,.008],GOLD,6,.15) for s in (-1,1) for z in (-.36,.36)],bevel=.012)
part('fell',[ball((0,.2,0),(2.4,1.3,1.2),SEA),ball((-.9,.7,-.1),(1.2,1.7,.9),SEA),ball((1.,.5,.1),(1.1,1.2,.8),DUSK)],melt=.16,tris=300,ao=.6,sharp=20)
part('fellcap',[ball((-.9,1.95,-.1),(.55,.5,.45),SNOW,.12),ball((1.,1.35,.1),(.48,.38,.4),SNOW,.12)],melt=.08,tris=150,ao=.3,sharp=20)
part('rune',[slab([(-.25,0),(.27,0),(.24,.8),(.1,1.02),(-.12,1.),(-.24,.75)],.16,STONE)]+[tube(q,.014,NEON,4,.9) for q in ([(-.1,.25,.09),(-.1,.62,.09)],[(-.1,.62,.09),(.02,.5,.09)],[(.09,.25,.09),(.09,.62,.09)],[(.02,.44,.09),(.16,.44,.09)],[(-.08,.78,.09),(.0,.88,.09),(.08,.78,.09)])],bevel=.03)
# ---- Pixel Arcadia: everything square, nothing borrowed
part('bit.body',[box((0,.3,0),(.42,.42,.36),WHITE),box((0,.3,.185),(.34,.26,.02),INK),box((-.08,.33,.2),(.06,.1,.015),NEON,1.),box((.08,.33,.2),(.06,.1,.015),NEON,1.),box((0,.58,0),(.04,.14,.04),STONE),box((0,.68,0),(.1,.1,.1),HOT,.7)],bevel=.012)
part('bit.foot',[box((0,.05,.03),(.14,.1,.2),STONE)],bevel=.01)
part('bit.mouth',[box((0,0,0),(.14,.04,.015),HOT,1.)],ao=0)
part('cabinet',[slab([(-.35,0),(.4,0),(.4,.75),(.55,.85),(.55,.92),(.22,1.02),(.12,1.5),(.3,1.6),(.3,1.85),(-.35,1.85)],.78,PLUM).at((0,0,0),(0,-90,0)),box((0,1.72,.32),(.7,.2,.03),MARI,.7),box((0,.4,.41),(.5,.3,.02),INK),box((0,.4,.425),(.05,.1,.01),HOT,.8)],bevel=.015)
part('screen',[box((0,0,0),(.62,.46,.02),INK,.0)],ao=0)
part('stick',[tube([(0,0,0),(0,.34,0)],.035,STONE,8),ball((0,.42,0),.12,BERRY,.2,12)],ao=.3)
part('stickbase',[box((0,.06,0),(.6,.12,.6),INK),ring(.12,.03,STONE,14,6).at((0,.12,0),(90,0,0))],bevel=.03)
part('button',[lathe([(.17,0),(.17,.06),(.13,.1),(.001,.105)],WHITE,16,.3)],ao=0)
part('token',[slab([(.26*math.cos(a),.26*math.sin(a)) for a in [i*pi/3+.52 for i in range(6)]],.07,GOLD,.25),star(.13,.055,4,.06,WHITE,.5),ring(.2,.014,WHITE,6,4,.3).at((0,0,.036),(0,0,30))],bevel=.01)
part('bumper',[lathe([(.34,0),(.34,.12),(.26,.16),(.26,.3),(.36,.34),(.36,.42),(.2,.5),(.001,.52)],HOT,18,.12),ring(.35,.025,WHITE,18,5,.6).at((0,.38,0),(90,0,0))],sharp=40)
part('cube',[box((0,0,0),(1,1,1),WHITE,.12)],bevel=.05,ao=0)
part('wyrm.head',[box((0,.05,0),(.5,.4,.5),LIME,.08),box((0,-.02,.38),(.4,.22,.32),LIME,.08),box((-.14,.2,.27),(.1,.12,.03),WHITE,.6),box((.14,.2,.27),(.1,.12,.03),WHITE,.6),box((-.14,.19,.29),(.045,.06,.02),INK),box((.14,.19,.29),(.045,.06,.02),INK),box((-.16,.34,-.08),(.09,.2,.09),MARI,.2),box((.16,.34,-.08),(.09,.2,.09),MARI,.2)],bevel=.015)
part('wyrm.jaw',[box((0,-.05,.24),(.38,.08,.42),LIME,.08),box((0,.005,.26),(.28,.03,.3),HOT,.3)],bevel=.01)
part('cassette',[box((0,.32,0),(1.,.64,.14),TEAL),box((0,.38,.075),(.8,.36,.01),CREAM,.1),box((0,.34,.082),(.5,.16,.01),INK),box((0,.08,.075),(.6,.12,.02),STONE)],bevel=.02)
part('reel',[lathe([(.075,0),(.075,.02),(.03,.02)],WHITE,12,.3).at((0,0,0),(90,0,0))]+[box((.055*math.cos(a),.055*math.sin(a),.02),(.03,.03,.02),INK) for a in (0,2.09,4.19)],ao=0)
# ---- Vehicles: riders face -z here, because the ride travels that way
def shell(w,l,h,c,rim,g=0.):
    v=[];f=[];n=13;m=9
    for j in range(m):
        t=j/(m-1); z=-l+2*l*t; k=math.sqrt(max(0,1-abs(2*t-1)**2.6)); up=h*(1+.3*abs(2*t-1)**3)
        for i in range(n): a=-pi/2+pi*i/(n-1); v.append((w*k*math.sin(a),up-(h*.95*(.25+.75*k))*math.cos(a)**.6 if abs(math.cos(a))>1e-6 else up,z))
    for j in range(m-1):
        for i in range(n-1): f.append((j*n+i,j*n+i+1,(j+1)*n+i+1,(j+1)*n+i))
    inner=[(V(a)*1.0)+V((0,.035,0)) for a in v]; b=len(v)
    s=P([*v,*[V((a.x*.93,a.y,a.z*.97)) for a in inner]],f+[tuple(b+i for i in reversed(q)) for q in f],c,g); e=[]
    for i in (0,n-1): e.append(tube([V(v[j*n+i])+V((0,.02,0)) for j in range(m)],.035,rim,6,.08))
    return [s]+e
def bench(z,w,c): return [box((0,.42,z),(w,.06,.34),c),box((0,.66,z+.2),(w,.42,.05),c,0,(-8,0,0))]
part('boat.leaf',shell(.85,2.1,.62,WALNUT,SAGE)+bench(-.55,1.3,CORAL)+bench(.35,1.35,CORAL)+bench(1.2,1.1,CORAL)+[tube([(0,.72,-2.0),(0,.86,-2.22),(0,.92,-2.36),(0,.88,-2.44)],[.035,.024,.017,.012],SAGE)],sharp=50)
part('boat.barrel',shell(.88,2.15,.66,DUSK,BRASS)+bench(-.55,1.35,WALNUT)+bench(.35,1.4,WALNUT)+bench(1.2,1.15,WALNUT)+[tube([(0,.76,-2.05),(0,.9,-2.3),(0,.92,-2.42)],[.04,.026,.016],WALNUT)],sharp=50)
part('boat.comet',shell(.85,2.0,.6,CORAL,BRASS)+bench(-.55,1.3,TEAL)+bench(.35,1.35,TEAL)+bench(1.2,1.1,TEAL)+[star(.1,.043,5,.04,CREAM,.6).at((0,.76,-2.08)),tube([(0,.7,-1.95),(0,.88,-2.25),(0,.92,-2.42)],[.028,.02,.014],BRASS)]+[ring(.24,.045,BRASS,16,6).at((s*.72,.12,z),(0,90,0)) for s in (-1,1) for z in (-1.,1.)],sharp=50)

part('boat.bed',[box((0,.2,0),(1.5,.14,3.7),WALNUT),box((0,.33,.1),(1.42,.16,3.4),CREAM),box((0,.42,.55),(1.52,.06,2.4),PLUM)]+[box((x,.455,z),(.24,.012,.24),c) for x,z,c in ((-.5,-.3,CORAL),(0,.1,TEAL),(.5,-.3,AMBER),(-.5,.6,AMBER),(.5,.6,CORAL),(0,1.0,CORAL),(-.5,1.5,TEAL),(.5,1.5,TEAL))]+bench(-.55,1.3,VELVET)+bench(.35,1.35,VELVET)+bench(1.2,1.1,VELVET)+[tube([(s*.72,.1,z),(s*.72,h,z)],.035,BRASS,8,.08) for s in (-1,1) for z,h in ((-1.85,.78),(1.85,1.3))]+[ball((s*.72,h,z),.06,BRASS,.25,9) for s in (-1,1) for z,h in ((-1.85,.82),(1.85,1.34))]+[tube([(-.72,.7,-1.85),(.72,.7,-1.85)],.026,BRASS,7,.08),tube([(-.72,1.2,1.85),(.72,1.2,1.85)],.026,BRASS,7,.08)]+[tube([(x,.25,1.85),(x,1.2,1.85)],.014,BRASS,5) for x in (-.48,-.24,0,.24,.48)]+[ring(.13,.035,BRASS,12,6).at((s*.68,.08,z),(0,90,0)) for s in (-1,1) for z in (-1.5,1.5)]+[tube([(0,.7,-1.86),(0,.86,-2.2),(0,.92,-2.36),(0,.88,-2.44)],[.026,.02,.016,.012],BRASS,7)],bevel=.012,sharp=50)

def trio(c): return bench(-.55,1.3,c)+bench(.35,1.35,c)+bench(1.2,1.1,c)
def prow(c): return [tube([(0,.72,-2.0),(0,.86,-2.22),(0,.92,-2.36),(0,.88,-2.44)],[.035,.024,.017,.012],c,7)]
part('boat.sleigh',shell(.84,2.0,.6,BERRY,GOLD)+trio(PINE)+prow(GOLD)+[tube([(s*.62,.06,1.9),(s*.62,.03,-1.6),(s*.62,.12,-2.05),(s*.62,.36,-2.2),(s*.62,.42,-2.02)],.035,GOLD,7,.1) for s in (-1,1)]+[tube([(s*.62,.05,z),(s*.6,.3,z)],.025,GOLD,6,.1) for s in (-1,1) for z in (-1.,0,1.)],sharp=50)
part('boat.junk',shell(.88,2.1,.62,LACQUER,GOLD)+trio(TEAL)+prow(GOLD)+[tube([(s*.7,.55,1.5),(s*.7,1.0,1.55)],.03,WALNUT,6) for s in (-1,1)],sharp=50)
part('boat.flower',shell(.92,2.1,.58,TEAL,MARI)+trio(HOT)+prow(MARI)+[ball((s*.9*math.sqrt(max(0,1-abs(z/2.1)**2.6)),.66,z),.07,c,.2,7) for s in (-1,1) for z,c in ((-1.5,MARI),(-1.,HOT),(-.5,GOLD),(0,MARI),(.5,HOT),(1.,GOLD),(1.5,MARI))],sharp=50)
part('boat.long',shell(.82,2.2,.6,BARK,SAND)+trio(SEA)+[tube([(0,.68,-2.1),(0,.86,-2.28),(0,.93,-2.4),(0,.88,-2.46)],[.045,.03,.02,.012],SAND,7)]+[lathe([(.17,0),(.17,.03),(.05,.06)],c,14,.03).at((s*.85*math.sqrt(1-abs(z/2.2)**2.6),.46,z),(0,0,-90*s)) for s in (-1,1) for z,c in ((-1.,BERRY),(-.35,GOLD),(.3,TEAL),(.95,BERRY))],sharp=50)
part('boat.cart',[box((0,.32,0),(1.5,.36,3.6),PLUM),box((0,.16,0),(1.3,.1,3.3),INK),box((0,.52,-1.5),(1.3,.06,.5),INK),box((-.42,.56,-1.5),(.26,.05,.08),WHITE,.5),box((-.42,.56,-1.5),(.08,.05,.26),WHITE,.5),box((.3,.56,-1.42),(.12,.06,.12),HOT,.8),box((.5,.56,-1.58),(.12,.06,.12),LIME,.8)]+[box((s*.76,.34,0),(.03,.06,3.5),NEON,1.) for s in (-1,1)]+trio(TEAL)+[tube([(0,.5,-1.8),(0,.8,-2.2),(0,.92,-2.4),(0,.88,-2.46)],[.03,.022,.016,.012],STONE,6)],bevel=.02,sharp=40)

vb=b'';ib=b'';head=b'';nv=ni=0
for name,piv,size,verts,idx in parts:
    b=name.encode(); head+=struct.pack('<H',len(b))+b+struct.pack('<4f4i',*piv,size,nv,len(verts),ni,len(idx))
    for p,n,c in verts: vb+=struct.pack('<3f4b4B',*p,*(max(-127,min(127,round(a*127))) for a in n),0,*(max(0,min(255,round(a*255))) for a in c))
    ib+=struct.pack(f'<{len(idx)}I',*(i+nv for i in idx)); nv+=len(verts); ni+=len(idx)
open(OUT,'wb').write(b'TOY1'+struct.pack('<3i',len(parts),nv,ni)+head+vb+ib)
print(f'FORGED {len(parts)} parts, {nv} vertices, {ni//3} triangles, {os.path.getsize(OUT)//1024} KiB, {time.time()-T0:.0f}s')
print('TRIS '+' '.join(f'{p[0]}:{len(p[4])//3}' for p in parts))

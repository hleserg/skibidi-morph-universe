"""Generate the expedition GeckoLib models and material atlas. Run from the project root."""
from pathlib import Path
import math
import json
from PIL import Image

assets = Path('src/main/resources/assets/gman_morph')
materials = ['black', 'plate', 'rim', 'red', 'lava', 'vent', 'ivory', 'gold',
             'beam', 'screen', 'reactor', 'hot', 'amber', 'lime', 'frost', 'violet',
             'crystal', 'iris', 'ring', 'rail']
colors = ['201f2a','494857','8c8f9e','a01125','de3816','25242e','fff2e4','b27737',
          'ff0022','ff0319','ff1700','ffbd7e','ffac00','3bff43','30edff','b00aff',
          'aa15fa','c508ff','ff4708','ffe641']
atlas = Image.new("RGBA", (256,128))
glow = Image.new("RGBA", atlas.size)
for i, hexcol in enumerate(colors):
    rgb = bytes.fromhex(hexcol)
    for x in range(32):
        for y in range(32):
            u,v = x-15.5,y-15.5
            r = math.hypot(u,v)
            edge = min(x,y,31-x,31-y)
            k = .74+(31-y)*.012+((x*13+y*23)%11)*.006
            white = 0
            if i < 8:
                if i == 5 and y%5<2: k = .18
                if edge <= 1: k = .25
                if edge == 2: k = 1.65 if y < 16 else .56
                if abs(u) == abs(v) == 11.5: white = 75
                if i in (0,1,3) and y==25 and 10<x<21: white=48
            elif i == 9:
                k = max(.26,1.22-r*.048) * (.66 if y%3==0 else 1)
                white = max(0,100-14*abs(v)) if (x+y*17)%19 else 64
            elif i in (10,16,17,18):
                k = 1.1 if r<12.5 else .23
                if 8<r<10 or 12<r<13: white=110
                if 10<=r<=12: k=.38
                if r<8: white=max(0,253-int(r*29))
                if i==17 and abs(u)<2 and abs(v)<7: k=.12; white=0
            else:
                k = 1.1-edge*.01 if edge>=2 else .65
                white = max(0,157-int(abs(u)*16))
            pixel = tuple(min(255,int(c*k+white)) for c in rgb)+(255,)
            pos = ((i%8)*32+x,(i//8)*32+y)
            atlas.putpixel(pos,pixel)
            if i>=8:
                glow.putpixel(pos,tuple(int(c*.65) for c in pixel[:3])+(255,))
for img,suffix in [(atlas,''),(glow,'_glow')]:
    img.save(assets/f'textures/entities/expedition{suffix}.png')

bones = []
def joint(name, pivot, parent='root'):
    b={'name':name,'pivot':list(pivot),'cubes':[]}
    if parent: b['parent']=parent
    bones.append(b)
    return b['cubes']

def box(b, mat, x,y,z, w,h,d, angle=0, tilt=0, yaw=0, face=None):
    def tex(m):
        n=materials.index(m)
        return {'uv':[32*(n%8)+1,32*(n//8)+1],'uv_size':[30,30]}
    c={'origin':[round(x-w/2,3),round(y-h/2,3),round(z-d/2,3)],'size':[w,h,d],
       'uv':{f:tex(face if face and f=='north' else mat) for f in ('north','south','up','down','east','west')}}
    if angle or tilt or yaw:
        c.update(pivot=[x,y,z],rotation=[tilt,yaw,angle])
    b.append(c)

def ring(b, x,y,z, r, mat, depth=2, width=1.5):
    for i in range(8):
        a=math.pi*i/4
        box(b,mat,round(x+r*math.cos(a),3),round(y+r*math.sin(a),3),z,width,round(.83*r,2),depth,45*i)

def cycle(a,b,axis='rotation'):
    return {axis:{'0.0':a,'0.5':b,'1.0':a}}

def save(name, idle, walk, attack):
    geo={'format_version':'1.12.0','minecraft:geometry':[{'description':{
        'identifier':'geometry.'+name,'texture_width':256,'texture_height':128,
        'visible_bounds_width':8,'visible_bounds_height':6,'visible_bounds_offset':[0,2,0]},'bones':bones}]}
    anim={'format_version':'1.8.0','animations':{}}
    for clip,parts in [('idle',idle),('walk',walk),('attack',attack)]:
        anim['animations'][clip]={'loop':True,'animation_length':1,'bones':parts}
    for path,obj in [(assets/f'geo/{name}.geo.json',geo),(assets/f'animations/{name}.animation.json',anim)]:
        path.write_text(json.dumps(obj,separators=(',',':'))+'\n',encoding='utf-8')
    print(name,sum(len(b['cubes']) for b in bones))
    bones.clear()

def monitor(b,x,y,z,w,h):
    box(b,'black',x,y,z,w,h,5,face='rim')
    box(b,'red',x,y,z-2.6,w-1,h-1,1)
    box(b,'screen',x,y,z-3.15,w-2,h-2,.35)
    box(b,'beam',x,y-h*.5+.35,z-3,w*.5,.55,1)
    for s in (-1,1):
        box(b,'rim',x+s*(w/2-.55),y,z-1,1.2,h-1,4)
        box(b,'red',x+s*(w/2-.6),y+h/2-.7,z-2,1.6,1.5,3)

root=joint('root',(0,0,0),None)
chest=joint('hull',(0,26,0))
box(chest,'black',0,35,0,17,21,11)
box(chest,'plate',0,40,0,23,12,12)
box(chest,'red',0,45,0,22,3,13)
box(chest,'black',0,26,0,16,5,12,face='vent')
box(chest,'beam',0,26,-6.2,5,1.4,1)
box(chest,'vent',0,38,7,18,18,6)
box(chest,'reactor',0,38,-7,11,11,3)
ring(chest,0,38,-8,6.1,'black',3,2)
ring(chest,0,38,-9.6,5.25,'beam',1,1)
head=joint('head',(0,48,0),'hull')
box(chest,'rim',0,48,0,8,6,6)
monitor(head,0,55,-1,20,12)
box(head,'vent',0,55,2,18,8,3)
box(head,'beam',0,55,3.8,14,1.25,1)
for s,side in [(-1,'left'),(1,'right')]:
    box(head,'black',s*10.4,59,0,2,10,3,-s*20)
    box(head,'beam',s*11.8,63,0,1,3,2,-s*20)
    box(head,'black',s*5.2,56,-4.55,.6,5,.3,s*40)
    box(head,'black',s*4.4,53,-4.55,.5,2,.3,-s*32)
    monitor(chest,s*17.5,49,1,13,9)
    box(chest,'black',s*13,46,3,6,6,5)
    box(chest,'red',s*9,33,-5,4,12,4,-s*28)
    box(chest,'beam',s*8.6,33,-7,1.1,10,1,-s*28)
    box(chest,'plate',s*10,41,-5,7,5,5,s*27)
    box(chest,'beam',s*10,42,-7.8,6,1,1,s*27)
    box(chest,'black',s*11,43,9,5,24,5,-s*22)
    box(chest,'red',s*14.5,52,9,3,13,4,-s*22)
    box(chest,'beam',s*13,49,12,1.6,14,1,-s*22)
    box(chest,'hot',s*9,30,9,3,4,3)
    box(chest,'black',s*8,21,3,5,19,8,s*13)
    leg=joint(side+'Leg',(s*4.5,25,0))
    box(leg,'plate',s*4.6,16,0,7.5,19,8)
    box(leg,'black',s*4.6,8,0,8.5,14,9)
    box(leg,'red',s*4.6,13,-4.6,7,5,2)
    box(leg,'beam',s*4.6,12.5,-5.7,5,1,.5)
    box(leg,'black',s*4.6,2,-2,9,4,13)
    box(leg,'rim',s*4.6,1,-3,9.1,1,11)
    arm=joint(side+'Arm',(s*15,43,0),'hull')
    box(arm,'black',s*16,36,0,8,17,9,-s*6)
    box(arm,'red',s*16,41,-1,10,6,11,-s*9)
    box(arm,'black',s*17,27,-2,9,14,11,face='vent')
    box(arm,'rim',s*17,20,-2,8,3,9)
    box(arm,'beam',s*17,32,-2,9.5,1.5,11.5)
    box(arm,'beam',s*17,23,-2,9.5,1.5,11.5)
    box(arm,'black',s*17,17,-2,7,6,8)
    if s==1:
        box(arm,'black',20,27,-10,11,12,18)
        box(arm,'reactor',20,27,-19,10,10,2)
        ring(arm,20,27,-20,5.8,'red',3,2)
        for t in (-1,1):
            box(arm,'beam',20+t*5,27,-11,2,3,16)
    else:
        box(arm,'red',-17,25,-9,10,5,6)
        box(arm,'beam',-19,15,-11,6,25,2,-12)
        box(arm,'hot',-21,14,-12.1,1.1,24,.55,-12)
        box(arm,'beam',-17,4,-11,3,7,2,-12)
        box(arm,'black',-16,19,-10,2,14,3,-12)
idle={'hull':cycle([0,0,0],[0,.6,0],'position'),'head':cycle([0,-4,0],[0,4,0])}
walk={'hull':cycle([0,0,0],[0,.8,0],'position'),
      'leftLeg':cycle([-14,0,0],[14,0,0]),'rightLeg':cycle([14,0,0],[-14,0,0])}
attack={'leftArm':{'rotation':{'0.0':[0,0,0],'0.27':[113,-16,24],'0.6':[36,36,-19],'1.0':[0,0,0]}},
        'rightArm':cycle([0,0,0],[20,5,0]),'hull':cycle([0,-10,0],[5,18,0])}
save('infected_titan_tv',idle,walk,attack)

# Three jointed light bars, a green optical band and a red undercarriage.
b=joint('root',(0,9,0),None)
for y,w,d,mat in [(3,6,6,'beam'),(6,12,10,'black'),(9,18,15,'plate'),(11,21,17,'black'),(13,15,12,'vent')]:
    box(b,mat,0,y,0,w,3,d)
box(b,'beam',0,9,-7.6,9,1,1)
box(b,'ivory',0,18,0,8,8,7)
box(b,'black',0,21,0,10,5,9)
box(b,'black',0,18,-3.6,9,3,1)
box(b,'lime',0,18,-4.25,7,1.7,.6)
for s in (-1,0,1):
    box(b,'black',3*s,24,0,2,7,4,-24*s)
    box(b,'rim',5*s,9,-7.4,1.2,4,1)
    part=joint('arm'+str(s+1),(s*8,12,4))
    if s:
        box(part,'black',s*14,14,3,14,2.4,3,14*s)
        box(part,'plate',s*23,12,2,3,12,3,36*s)
        box(part,'black',s*26,8,1,5,14,4,-s*21)
        box(part,'amber',s*26,8,-1,3.5,12,1,-s*21)
    else:
        box(part,'black',0,24,6,3,26,3)
        box(part,'black',0,35,2,20,5,5,15)
        box(part,'amber',0,35,-1,18,3,2,15)
hover=cycle([0,0,0],[0,1,0],'position')
save('canyon_reaper',{'root':hover,'arm1':cycle([0,0,-8],[0,0,8])},
     {'root':cycle([5,0,-7],[5,0,7])},
     {'arm0':cycle([0,0,0],[0,-60,42]),'arm2':cycle([0,0,0],[0,60,-42]),'arm1':cycle([0,0,0],[-55,0,0])})

b=joint('root',(0,12,0),None)
box(b,'crystal',0,12,0,15,15,15,face='iris')
for s in [-1,1]:
    for t in [-1,1]:
        box(b,'black',s*7,12,t*7,2,17,2)
        box(b,'violet',s*7,12,t*7,2.5,4,2.5)
        box(b,'black',0,12+s*7,t*7,13,2,2)
orb=joint('orbit',(0,12,0))
for s in [-1,1]:
    box(orb,'violet',s*14,12,0,6,6,6,45,45)
    box(orb,'crystal',0,12+s*11,0,4,4,4,45)
spin={'rotation':{str(i/4):[0,90*i,0] for i in range(5)}}
save('void_prism',{'root':hover,'orbit':spin},{'root':cycle([0,0,12],[0,0,-12]),'orbit':spin},
     {'root':cycle([0,0,-45],[0,0,45]),'orbit':spin})

for name,energy in [('siege_walker','beam'),('sky_sentry','frost')]:
    b=joint('root',(0,12,0),None)
    dark='black' if energy=='beam' else 'ivory'
    box(b,dark,0,14,0,18,11,17)
    box(b,'vent',0,19,0,14,5,12)
    box(b,'black',0,15,-9,16,7,3)
    box(b,energy,0,15,-11,13,2,1)
    for s in (-1,1):
        box(b,dark,s*9,21,1,5,6,19)
        box(b,energy,s*9,21,-9,4,4,2)
        box(b,energy,s*9,10,1,2,2,15)
        for t in (-1,1):
            box(b,'plate',s*12,12,t*7,10,4,4,s*22)
            box(b,dark,s*17,8,t*7,4,15,5,s*17)
            box(b,energy,s*17,8,t*7-2.6,2,10,1,s*17)
            box(b,'black',s*19,2,t*7,6,3,7)
    if energy=='frost':
        ring(b,0,22,8,8,'gold',2,1.6)
        for s in (-1,1):
            for i in range(3):
                box(b,'ivory',s*(14+4*i),21-i*3,5,4,14-i*2,3,-s*30)
                box(b,'frost',s*(14+4*i),21-i*3,3,1,11-i*2,1,-s*30)
    save(name,{'root':hover},{'root':cycle([0,0,-5],[0,0,5])},{'root':cycle([0,0,0],[-12,0,0])})

# Small handheld sprites are defined in item texture coordinates.
def item(name, pixels):
    palette={'o':'175571','c':'3df5ed','w':'eeffff','g':'f9be34','p':'7020ae','v':'d765ff','b':'30214c'}
    img=Image.new("RGBA",(16,16))
    for y,row in enumerate(pixels):
        for x,m in enumerate(row):
            if m in palette: img.putpixel((x,y),tuple(bytes.fromhex(palette[m]))+(255,))
    img.save(assets/f'textures/item/{name}.png')
    model={'parent':'minecraft:item/handheld' if name!='void_shard' else 'minecraft:item/generated',
           'textures':{'layer0':'gman_morph:item/'+name}}
    (assets/f'models/item/{name}.json').write_text(json.dumps(model)+'\n')

item('divine_blade',[
'.............occ','............ocwc','...........ocwco','..........ocwco.',
'.........ocwco..','........ocwco...','.......ocwco....','..gc..ocwco.....',
'..cgcocwco......','...cggwco.......','....gwggc.......','...ocgccgc......',
'..oco...cg......','.oco............','gco.............','gg..............'])
item('divine_pickaxe',[
'...........oo...','.....ooocccgco..','...ooccwwwcggc..','..ocwwwwccgcwco.',
'.occoccoogccwco.','..oo....ocoocwco','.......oco..owco','......oco...owco',
'.....ogo....owco','....oco.....oco.','...oco......oco.','..oco.......oo..',
'.oco............','ogo.............','co..............','................'])
item('void_shard',[
'.......bb.......','.....bbvvbb.....','...bbpvvvvpbb...','..bpvwwvvvvvpb..',
'.bpvwvvppppvvpb.','.bvvvppbbbbppvb.','.bvvpbbvwwvbppb.','.bvvpbbvwwvbppb.',
'.bvvppbvvvvbppb.','.bpvvppbbbbpppb.','.bppvvvvvvvpppb.','..bpppvvvppppb..',
'...bbppvvppbb...','.....bbppbb.....','.......bb.......','................'])

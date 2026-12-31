#!/usr/bin/env python3
"""Gets the pictures for train_person_model.py: people cut out of Open Images V7, at most 256 pixels large.

Usage: tools/get_body_pictures.py validation|test how_many_pictures folder

The folder needs classes.csv, from
https://storage.googleapis.com/openimages/v5/class-descriptions-boxable.csv
"""
import csv, io, os, pickle, random, sys, urllib.request
from collections import defaultdict
from concurrent.futures import ThreadPoolExecutor
from PIL import Image
S=os.path.join(sys.argv[3],'')
split,limit=sys.argv[1],int(sys.argv[2])
f=S+f'{split}.csv'
if not os.path.exists(f): urllib.request.urlretrieve(f'https://storage.googleapis.com/openimages/v5/{split}-annotations-bbox.csv',f)
names={r[0]:r[1] for r in csv.reader(open(S+'classes.csv'))}
W={k:v for k,v in names.items() if v in('Man','Woman','Boy','Girl')}
boxes=defaultdict(list)
for r in csv.DictReader(open(f)):
    n=W.get(r['LabelName'])
    if n and r['IsGroupOf']=='0' and r['IsDepiction']=='0':
        boxes[r['ImageID']].append((n,*[float(r[k]) for k in('XMin','YMin','XMax','YMax')],r['IsTruncated']))
ids=sorted(boxes); random.Random(1).shuffle(ids); print(split,'images',len(ids),flush=True)
def get(i):
    try:
        d=urllib.request.urlopen(f'https://open-images-dataset.s3.amazonaws.com/{split}/{i}.jpg',timeout=30).read()
        im=Image.open(io.BytesIO(d)).convert('RGB')
    except Exception: return []
    out=[]
    for n,x0,y0,x1,y1,t in boxes[i][:6]:
        b=[x0*im.width,y0*im.height,x1*im.width,y1*im.height]
        if min(b[2]-b[0],b[3]-b[1])<60: continue
        c=im.crop([int(v) for v in b]); s=256/max(c.size)
        if s<1: c=c.resize((max(1,int(c.width*s)),max(1,int(c.height*s))),Image.LANCZOS)
        o=io.BytesIO(); c.save(o,'JPEG',quality=88); out.append((i,n,t,o.getvalue()))
    return out
res=[]
with ThreadPoolExecutor(16) as ex:
    for k,o in enumerate(ex.map(get,ids[:limit])):
        res+=o
        if k%2000==0: print(k,len(res),flush=True)
pickle.dump(res,open(S+f'{split}.pkl','wb')); print('done',len(res))

import sys
from video import *
pairs=[(0,2.5),(1,4.8),(2,3.5),(3,1.9),(3,5.5),(4,7.5),(5,2.0),(5,5.0),(6,2.0),(7,5.5),(8,3.0),(9,5.5),(10,4.5),(11,3.0)]
ims=[]
for si,t in pairs:
    b=frame(si,int(t*FPS)); ims.append(Image.frombytes('RGB',(W,H),b).resize((360,640)))
sheet=Image.new('RGB',(360*7,640*2),'white')
for k,im in enumerate(ims): sheet.paste(im,((k%7)*360,(k//7)*640))
sheet.save('keyframes.jpg',quality=85)

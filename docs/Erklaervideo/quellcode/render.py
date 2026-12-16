import subprocess, os, sys, time
from multiprocessing import Pool
from video import SCENES, frame, W, H, FPS
def job(args): return frame(*args)
if __name__=='__main__':
    os.makedirs('parts',exist_ok=True)
    only=sys.argv[1:]
    with Pool(2) as pool:
        for si,(name,fn,dur) in enumerate(SCENES):
            if only and name not in only: continue
            n=int(round(dur*FPS)); tmp=f'parts/{si:02d}_{name}.tmp.mp4'; fin=f'parts/{si:02d}_{name}.mp4'
            t0=time.time()
            p=subprocess.Popen(['ffmpeg','-y','-loglevel','error','-f','rawvideo','-pix_fmt','rgb24','-s',f'{W}x{H}','-r',str(FPS),'-i','-',
                                '-c:v','libx264','-crf','19','-preset','veryfast','-pix_fmt','yuv420p','-r',str(FPS),tmp],stdin=subprocess.PIPE)
            for b in pool.imap(job,[(si,i) for i in range(n)],chunksize=4): p.stdin.write(b)
            p.stdin.close()
            if p.wait()==0: os.replace(tmp,fin); print(name,n,'frames',round(time.time()-t0,1),'s',flush=True)
            else: print('FEHLER',name); sys.exit(1)

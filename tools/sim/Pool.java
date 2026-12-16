import de.wichtelwuerfel.app.*;
import java.util.*;
public class Pool { public static void main(String[] a){
  for (int pct : new int[]{17,35,50}) { StringBuilder sb=new StringBuilder(pct+"%: ");
    for (int n : new int[]{4,8,12,20}) {
      long sum=0; int k=400; Random rr=new Random(n); GameEngine.Rules ru=new GameEngine.Rules(); ru.poolSixPct=pct;
      for (int x=0;x<k;x++){ Game g=new Game(); for(int i=0;i<n;i++) g.players.add(new Player("p"+i,"P"+i,i+1,i)); GameEngine.start(g); int t=0;
        while(GameEngine.poolPhase(g)){ int p=g.current; int m=g.giftAt.get(p); GameEngine.roll(g, m==Game.NONE?0:m, ru);
          if(g.phase.equals(Game.PHASE_PICK)){ List<Integer> pl=g.poolGifts(); GameEngine.pick(g, m==Game.NONE?pl.get(rr.nextInt(pl.size())):-1);} else if(g.phase.equals(Game.PHASE_SWAP)) GameEngine.swap(g,-1);
          GameEngine.continueAfterResult(g); t++; }
        sum+=t; }
      sb.append("n="+n+" ~"+(sum/k)+"  ");
    } System.out.println(sb); } }}

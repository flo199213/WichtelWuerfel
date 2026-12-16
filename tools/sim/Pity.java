import de.wichtelwuerfel.app.*;
import java.util.*;
public class Pity { public static void main(String[] a){
  Random r=new Random(3); int maxRun=0, games=1500; long turns=0, pool=0;
  for(int gi=0;gi<games;gi++){ int n=2+r.nextInt(23); Game g=new Game();
    for(int i=0;i<n;i++) g.players.add(new Player("p"+i,"P"+i,i+1,i)); GameEngine.start(g);
    GameEngine.Rules ru=new GameEngine.Rules(); int t=0, run=0, poolEnd=-1;
    while(!g.isFinished()){ int p=g.current; int m=g.giftAt.get(p);
      boolean due=GameEngine.pityDue(g,ru); boolean poolPh=GameEngine.poolPhase(g);
      boolean sixPossible = poolPh || (m!=Game.NONE && GameEngine.sixAllowed(g,p,m) && !(GameEngine.allUnwrapped(g)));
      int roll=GameEngine.roll(g, m==Game.NONE?0:m, ru);
      if(due && sixPossible && roll!=6) throw new RuntimeException("pity missed");
      if(roll==6) run=0; else { run++; }
      if (!poolPh && poolEnd<0) poolEnd=t;
      if(g.phase.equals(Game.PHASE_PICK)){ List<Integer> pl=g.poolGifts(); GameEngine.pick(g, m==Game.NONE?pl.get(r.nextInt(pl.size())):-1);}
      else if(g.phase.equals(Game.PHASE_SWAP)){ List<Integer> tg=GameEngine.swapTargets(g); GameEngine.swap(g, tg.isEmpty()?-1:tg.get(r.nextInt(tg.size())));}
      GameEngine.continueAfterResult(g); if(++t>100000) throw new RuntimeException("no end"); }
    turns+=t; pool+=poolEnd; }
  System.out.println("OK Pity. Züge avg "+turns/games+", Verteilphase avg "+pool/games);
}}

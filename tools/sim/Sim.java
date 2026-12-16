import de.wichtelwuerfel.app.*;
import java.util.*;
public class Sim {
  public static void main(String[] a) throws Exception {
    Random r = new Random(1);
    long totalTurns=0, poolTurns=0, endgameTurns=0, endgames=0; int games=3000, maxT=0, maxEnd=0;
    for (int gi=0; gi<games; gi++) {
      int n = 2 + r.nextInt(23);
      Game g = new Game();
      List<Integer> cols = new ArrayList<>(); for (int i=1;i<=24;i++) cols.add(i); Collections.shuffle(cols, r);
      for (int i=0;i<n;i++) g.players.add(new Player("p"+i, "P"+i, cols.get(i), i));
      GameEngine.start(g);
      GameEngine.Rules rules = new GameEngine.Rules();
      int t=0, allOpenMsgs=0, distMsgs=0, endStart=-1, poolEnd=-1;
      while (!g.isFinished()) {
        if (!g.phase.equals(Game.PHASE_TURN)) throw new RuntimeException("phase "+g.phase);
        int p = g.current;
        List<Integer> ch = GameEngine.turnChoices(g);
        boolean poolPh = GameEngine.poolPhase(g);
        if (poolPh != ch.contains(GiftTileView.NO_GIFT)) throw new RuntimeException("no-gift tile");
        int mine = g.giftAt.get(p);
        int tap = mine==Game.NONE ? GiftTileView.NO_GIFT : mine;
        boolean own = mine!=Game.NONE && g.players.get(p).colorId==mine, open=g.unwrapped.contains(mine);
        boolean endgame = GameEngine.allUnwrapped(g);
        if (endgame && endStart<0) endStart=t;
        if (!poolPh && poolEnd<0) poolEnd=t;
        rules.elapsedMs = t * 30_000L;
        int unBefore=g.unwrapped.size();
        int roll = GameEngine.roll(g, tap, rules);
        if (poolPh && g.unwrapped.size()!=unBefore) throw new RuntimeException("unwrap in pool phase");
        if (!poolPh && roll==6 && (own||open)) throw new RuntimeException("illegal 6");
        if (poolPh && roll==6 && !g.phase.equals(Game.PHASE_PICK)) throw new RuntimeException("6 no pick");
        if (g.lastText.contains("letzte eingepackte")) allOpenMsgs++;
        if (g.phase.equals(Game.PHASE_PICK)) {
          List<Integer> pool=g.poolGifts();
          GameEngine.pick(g, (mine!=Game.NONE && r.nextInt(3)==0) ? -1 : pool.get(r.nextInt(pool.size())));
          if (g.lastText.contains("alle Geschenke verteilt")) distMsgs++;
        } else if (g.phase.equals(Game.PHASE_SWAP)) {
          List<Integer> tg = GameEngine.swapTargets(g);
          int choice;
          if (endgame) {
            choice=-1; int best=Integer.MAX_VALUE;
            for (int q : tg) { List<Integer> c=new ArrayList<>(g.giftAt); int qs=c.indexOf(q); Collections.swap(c,p,qs); int f=0; for(int i=0;i<n;i++) if(c.get(i)==g.players.get(i).colorId) f++; if(f<best){best=f;choice=q;} }
          } else choice = (tg.isEmpty()||r.nextInt(4)==0) ? -1 : tg.get(r.nextInt(tg.size()));
          GameEngine.swap(g, choice);
        }
        Set<Integer> seen=new HashSet<>(); int none=0;
        for (int x : g.giftAt) { if (x==Game.NONE) none++; else if(!seen.add(x)) throw new RuntimeException("dup"); }
        if (none != g.poolGifts().size()) throw new RuntimeException("pool mismatch");
        if (g.phase.equals(Game.PHASE_RESULT)) GameEngine.continueAfterResult(g);
        if (++t > 500000) throw new RuntimeException("no end");
      }
      if (allOpenMsgs>1 || distMsgs!=1) throw new RuntimeException("msgs "+allOpenMsgs+" "+distMsgs);
      totalTurns+=t; maxT=Math.max(maxT,t); poolTurns+=poolEnd;
      if (endStart>=0) { endgames++; endgameTurns+=t-endStart; maxEnd=Math.max(maxEnd,t-endStart); }
    }
    System.out.println("OK. Züge avg "+(totalTurns/games)+" max "+maxT+" | Verteilphase avg "+(poolTurns/games)+" | Endspiel avg "+String.format("%.2f",(double)endgameTurns/endgames)+" max "+maxEnd);
    for (int n : new int[]{4,8,12,20}) {
      long sum=0; int k=400; Random rr=new Random(n);
      for (int x=0;x<k;x++){ Game g=new Game(); for(int i=0;i<n;i++) g.players.add(new Player("p"+i,"P"+i,i+1,i)); GameEngine.start(g); int t=0;
        while(GameEngine.poolPhase(g)){ int p=g.current; int m=g.giftAt.get(p); GameEngine.roll(g, m==Game.NONE?0:m, new GameEngine.Rules());
          if(g.phase.equals(Game.PHASE_PICK)){ List<Integer> pl=g.poolGifts(); GameEngine.pick(g, m==Game.NONE?pl.get(rr.nextInt(pl.size())):-1);} else if(g.phase.equals(Game.PHASE_SWAP)) GameEngine.swap(g,-1);
          GameEngine.continueAfterResult(g); t++; }
        sum+=t; }
      System.out.println("n="+n+": Verteilphase ~"+(sum/k)+" Züge");
    }
  }
}

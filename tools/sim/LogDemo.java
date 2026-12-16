import de.wichtelwuerfel.app.*;
import java.util.*;
/** Plays one short random game and prints the announcements and the game log. */
public class LogDemo { public static void main(String[] a){
  Random r=new Random(5); Game g=new Game(); String[] nm={"Melanie","Kirill","Anna"};
  for(int i=0;i<3;i++) g.players.add(new Player("p"+i,nm[i],i+1,i));
  GameEngine.start(g); GameEngine.Rules rules=new GameEngine.Rules(); int t=0;
  while(!g.isFinished() && t<200){ int p=g.current; int m=g.giftAt.get(p);
    GameEngine.roll(g, m==Game.NONE?GiftTileView.NO_GIFT:m, rules);
    if(g.phase.equals(Game.PHASE_PICK)){ List<Integer> pl=g.poolGifts(); GameEngine.pick(g, pl.get(r.nextInt(pl.size()))); }
    else if(g.phase.equals(Game.PHASE_SWAP)){ List<Integer> tg=GameEngine.swapTargets(g); GameEngine.swap(g, tg.isEmpty()?-1:tg.get(r.nextInt(tg.size()))); }
    if(t<6||g.isFinished()) System.out.println("  SAGT: "+g.lastText);
    GameEngine.continueAfterResult(g); t++; }
  for(Game.LogEntry e: g.log) System.out.println(e.text);
}}

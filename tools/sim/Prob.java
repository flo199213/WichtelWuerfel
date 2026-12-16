import de.wichtelwuerfel.app.*;
public class Prob { public static void main(String[] a){
  System.out.println(GameEngine.probabilityText(new double[]{0,0.13,0.13,0.13,0.13,0.13,0.35}));
  System.out.println(GameEngine.probabilityText(new double[]{0,0.2,0.2,0.2,0.2,0.2,0}));
  System.out.println(GameEngine.probabilityText(new double[]{0,0,0.5,0,0.5,0,0}));
  System.out.println(GameEngine.probabilityText(new double[]{0,1.0/6,1.0/6,1.0/6,1.0/6,1.0/6,1.0/6}));
}}

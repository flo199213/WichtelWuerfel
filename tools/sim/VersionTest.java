import java.lang.reflect.Method;
/** Checks UpdateChecker.compareVersions (release tag vs. installed versionName). */
public class VersionTest { public static void main(String[] a) throws Exception {
  Method m=Class.forName("de.wichtelwuerfel.app.UpdateChecker").getDeclaredMethod("compareVersions",String.class,String.class); m.setAccessible(true);
  String[][] cases={{"v1.11.0","1.10.0","+"},{"v1.10.0","1.10.0","0"},{"v1.9.0","1.10.0","-"},{"v2.0.0","1.99.9","+"},{"v1.10.1","1.10","+"},{"v1.0.0","1.0","0"},{"","1.0","-"}};
  for(String[] c:cases){ int r=(Integer)m.invoke(null,c[0],c[1]); String s=r>0?"+":r<0?"-":"0"; System.out.println(c[0]+" vs "+c[1]+" -> "+s+(s.equals(c[2])?"  OK":"  FEHLER")); }
}}

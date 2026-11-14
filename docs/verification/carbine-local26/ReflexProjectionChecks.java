import dev.firearms.client.ReflexProjection;
import org.joml.Matrix4f;
import org.joml.Vector3f;
public class ReflexProjectionChecks {
 static final float Y=2.3455f;
 static int checks;
 static void check(boolean value,String why){checks++;if(!value)throw new AssertionError(why);}
 public static void main(String[] args){
  for(float yaw:new float[]{-179,-90,-35,0,45,90,179})for(float pitch:new float[]{-80,-40,0,40,80})for(float side:new float[]{-1,1})for(float fov:new float[]{36.4f,70,110}) {
   var worldToView=new Matrix4f().rotateX((float)Math.toRadians(pitch)).rotateY((float)Math.toRadians(yaw));
   var viewToWorld=new Matrix4f(worldToView).invert();
   var shot=viewToWorld.transformDirection(new Vector3f(0,0,-1));
   var gun=new Matrix4f().translate(0,-Y*.85f/16,-.32f).scale(.85f*side,.85f,.85f);
   var projection=new Matrix4f().perspective((float)Math.toRadians(fov),16f/9,.05f,512);
   var vanilla=ReflexProjection.lensPoint(worldToView,new Matrix4f(viewToWorld).mul(gun),worldToView,projection,70,shot,Y);
   var iris=ReflexProjection.lensPoint(new Matrix4f(),gun,worldToView,projection,70,shot,Y);
   check(vanilla!=null&&iris!=null,"steady ray visible at every camera rotation");
   check(vanilla.distance(iris)<.0001&&Math.abs(iris.x)<.0001&&Math.abs(iris.y-Y)<.0001,"pipelines agree at lens centre");
   // Slightly off-axis shot while turning must project to the same screen point in world and hand FOV.
   var localRay=new Vector3f(.006f,-.003f,-1);shot=viewToWorld.transformDirection(localRay,new Vector3f());
   var point=ReflexProjection.lensPoint(new Matrix4f(),gun,worldToView,projection,70,shot,Y);
   check(point!=null,"near-centre shot fits lens");
   var worldScreen=projection.transformProject(localRay,new Vector3f());
   var handProjection=new Matrix4f().perspective((float)Math.toRadians(70),16f/9,.05f,512);
   var dotInView=gun.transformPosition(new Vector3f(point).div(16));
   var handScreen=handProjection.transformProject(dotInView,new Vector3f());
   check(Math.abs(worldScreen.x-handScreen.x)<.00001&&Math.abs(worldScreen.y-handScreen.y)<.00001,"same world and hand pixel with different FOVs");
  }
  var gun=new Matrix4f().translate(1,-Y*.85f/16,-.32f).scale(.85f);
  var projection=new Matrix4f().perspective((float)Math.toRadians(70),16f/9,.05f,512);
  check(ReflexProjection.lensPoint(new Matrix4f(),gun,new Matrix4f(),projection,70,new Vector3f(0,0,-1),Y)==null,"never paint outside moving lens");
  check(ReflexProjection.lensPoint(new Matrix4f(),new Matrix4f(),new Matrix4f(),projection,70,new Vector3f(0,0,1),Y)==null,"reject rear-facing ray");
  System.out.println(checks+" projection checks passed");
 }
}

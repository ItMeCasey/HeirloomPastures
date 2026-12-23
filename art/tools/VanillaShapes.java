// Writes where every face of Minecraft's farm animals sits, for the painter. Run by art/scripts/vanilla_shapes.py.
import java.io.*; import java.lang.reflect.*; import java.util.*;
import net.minecraft.client.model.geom.*; import net.minecraft.client.model.geom.builders.*;
import com.mojang.blaze3d.vertex.PoseStack; import org.joml.*;
public class VanillaShapes {
  static StringBuilder out=new StringBuilder("{");
  static LayerDefinition make(String c,String m,Object...a) throws Exception{
    for(Method x:Class.forName("net.minecraft.client.model.animal."+c).getMethods())
      if(x.getName().equals(m)&&x.getParameterCount()==a.length){Object r=x.invoke(null,a); return r instanceof MeshDefinition d?LayerDefinition.create(d,64,64):(LayerDefinition)r;}
    throw new Exception(c+"."+m+" "+Arrays.toString(Class.forName("net.minecraft.client.model.animal."+c).getMethods()));}
  static void add(String name,LayerDefinition l){
    ModelPart root=l.bakeRoot(); if(out.length()>1)out.append(",\n"); out.append("\""+name+"\":["); boolean[] first={true};
    root.visit(new PoseStack(),(pose,path,i,cube)->{ for(ModelPart.Polygon p:cube.polygons){
      if(!first[0])out.append(",");first[0]=false; Vector3f n=pose.normal().transform(new Vector3f(p.normal()));
      out.append("{\"part\":\""+path+"\",\"cube\":"+i+",\"n\":["+n.x+","+n.y+","+n.z+"],\"v\":[");
      for(int k=0;k<4;k++){var v=p.vertices()[k];Vector3f q=pose.pose().transformPosition(new Vector3f(v.worldX(),v.worldY(),v.worldZ()));
        out.append((k>0?",":"")+"["+q.x*16+","+q.y*16+","+q.z*16+","+v.u()+","+v.v()+"]");}
      out.append("]}");}});
    out.append("]");}
  public static void main(String[] z) throws Exception{
    var N=CubeDeformation.NONE;
    String[][] all={{"cow","cow.CowModel","createBodyLayer"},{"cow_baby","cow.BabyCowModel","createBodyLayer"},{"sheep","sheep.SheepModel","createBodyLayer"},{"sheep_wool","sheep.SheepFurModel","createFurLayer"},{"sheep_baby","sheep.BabySheepModel","createBodyLayer"},{"pig","pig.PigModel","createBodyLayer"},{"pig_baby","pig.BabyPigModel","createBodyLayer"},{"chicken","chicken.AdultChickenModel","createBodyLayer"},{"chicken_baby","chicken.BabyChickenModel","createBodyLayer"},{"rabbit","rabbit.AdultRabbitModel","createBodyLayer"},{"rabbit_baby","rabbit.BabyRabbitModel","createBodyLayer"},{"goat","goat.GoatModel","createBodyLayer"},{"goat_baby","goat.BabyGoatModel","createBodyLayer"},{"horse","equine.AbstractEquineModel","createBodyMesh"},{"horse_baby","equine.BabyHorseModel","createBabyMesh"},{"bee","bee.AdultBeeModel","createBodyLayer"},{"bee_baby","bee.BabyBeeModel","createBodyLayer"},{"salmon","fish.SalmonModel","createBodyLayer"},{"cod","fish.CodModel","createBodyLayer"}};
    for(String[] a:all){ LayerDefinition l=null; Throwable e=null;
      for(Object[] args:new Object[][]{{},{N}}) try{l=make(a[1],a[2],args);break;}catch(Throwable t){e=t;}
      if(l==null){System.err.println(a[0]+": "+e+" "+e.getCause());continue;} add(a[0],l);}
    try(var w=new FileWriter(z[0])){w.write(out+"}");}
  }}

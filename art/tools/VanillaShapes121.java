// As VanillaShapes.java, for 1.21.1, whose animals the 1.x builds draw (1.20.1's are laid out the same). Run by art/scripts/coats_1x.py.
import java.io.*; import java.lang.reflect.*; import java.util.*;
import net.minecraft.client.model.geom.*; import net.minecraft.client.model.geom.builders.*;
import com.mojang.blaze3d.vertex.PoseStack; import org.joml.*;
public class VanillaShapes121 {
  static StringBuilder out=new StringBuilder("{");
  static Object field(Object o,String name) throws Exception{Field f=o.getClass().getDeclaredField(name);f.setAccessible(true);return f.get(o);}
  static void add(String name,String c,String m,Object...a) throws Exception{
    LayerDefinition l=null;
    for(Method x:Class.forName("net.minecraft.client.model."+c).getMethods())
      if(x.getName().equals(m)&&x.getParameterCount()==a.length){Object r=x.invoke(null,a); l=r instanceof MeshDefinition d?LayerDefinition.create(d,64,64):(LayerDefinition)r;}
    if(l==null) throw new Exception(c+"."+m);
    ModelPart root=l.bakeRoot(); if(out.length()>1)out.append(",\n"); out.append("\""+name+"\":["); boolean[] first={true};
    root.visit(new PoseStack(),(pose,path,i,cube)->{ try{ for(Object p:(Object[])field(cube,"polygons")){
      if(!first[0])out.append(",");first[0]=false; Vector3f n=pose.normal().transform(new Vector3f((Vector3f)field(p,"normal")));
      out.append("{\"part\":\""+path+"\",\"cube\":"+i+",\"n\":["+n.x+","+n.y+","+n.z+"],\"v\":[");
      Object[] vs=(Object[])field(p,"vertices");
      for(int k=0;k<4;k++){Vector3f q=pose.pose().transformPosition(new Vector3f((Vector3f)field(vs[k],"pos")).div(16));
        out.append((k>0?",":"")+"["+q.x*16+","+q.y*16+","+q.z*16+","+field(vs[k],"u")+","+field(vs[k],"v")+"]");}
      out.append("]}");} }catch(Exception e){throw new RuntimeException(e);} });
    out.append("]");}
  public static void main(String[] z) throws Exception{
    var N=CubeDeformation.NONE;
    add("cow","CowModel","createBodyLayer"); add("sheep","SheepModel","createBodyLayer"); add("sheep_wool","SheepFurModel","createFurLayer");
    add("pig","PigModel","createBodyLayer",N); add("chicken","ChickenModel","createBodyLayer"); add("rabbit","RabbitModel","createBodyLayer");
    add("goat","GoatModel","createBodyLayer"); add("horse","HorseModel","createBodyMesh",N); add("bee","BeeModel","createBodyLayer");
    add("salmon","SalmonModel","createBodyLayer"); add("cod","CodModel","createBodyLayer");
    try(var w=new FileWriter(z[0])){w.write(out+"}");}
  }}

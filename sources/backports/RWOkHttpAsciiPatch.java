import java.nio.file.*;
import java.util.*;
import java.util.jar.*;
import java.util.zip.*;
import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;

/** Narrow CVE-2021-0341 backport: reject non-ASCII host/SAN before Locale case folding. */
public final class RWOkHttpAsciiPatch implements Opcodes {
  static void guard(InsnList out, int local) {
    LabelNode nonnull=new LabelNode(),ascii=new LabelNode();
    out.add(new VarInsnNode(ALOAD,local));out.add(new JumpInsnNode(IFNONNULL,nonnull));
    out.add(new InsnNode(ICONST_0));out.add(new InsnNode(IRETURN));
    out.add(nonnull);out.add(new FrameNode(F_SAME,0,null,0,null));
    out.add(new FieldInsnNode(GETSTATIC,"java/nio/charset/StandardCharsets","US_ASCII","Ljava/nio/charset/Charset;"));
    out.add(new MethodInsnNode(INVOKEVIRTUAL,"java/nio/charset/Charset","newEncoder","()Ljava/nio/charset/CharsetEncoder;",false));
    out.add(new VarInsnNode(ALOAD,local));
    out.add(new MethodInsnNode(INVOKEVIRTUAL,"java/nio/charset/CharsetEncoder","canEncode","(Ljava/lang/CharSequence;)Z",false));
    out.add(new JumpInsnNode(IFNE,ascii));out.add(new InsnNode(ICONST_0));out.add(new InsnNode(IRETURN));
    out.add(ascii);out.add(new FrameNode(F_SAME,0,null,0,null));
  }
  public static void main(String[] args) throws Exception {
    Path source=Path.of(args[0]),target=Path.of(args[1]);
    if(Files.exists(target))throw new IllegalStateException("Output already exists");
    int classes=0,methods=0;
    try(JarFile input=new JarFile(source.toFile());JarOutputStream output=new JarOutputStream(Files.newOutputStream(target,StandardOpenOption.CREATE_NEW))) {
      Enumeration<JarEntry> entries=input.entries();
      while(entries.hasMoreElements()){
        JarEntry entry=entries.nextElement();byte[] data=input.getInputStream(entry).readAllBytes();
        if(entry.getName().endsWith("/internal/tls/OkHostnameVerifier.class")) {
          ClassNode node=new ClassNode();new ClassReader(data).accept(node,0);
          for(MethodNode method:node.methods) {
            if(!method.name.startsWith("verify")||!method.desc.startsWith("(Ljava/lang/String;")||!method.desc.endsWith(")Z"))continue;
            if((method.access&ACC_STATIC)!=0)throw new IllegalStateException("Unexpected static verifier");
            InsnList prefix=new InsnList();guard(prefix,1);
            if(method.desc.equals("(Ljava/lang/String;Ljava/lang/String;)Z"))guard(prefix,2);
            method.instructions.insert(prefix);method.maxStack=Math.max(method.maxStack,2);methods++;
          }
          ClassWriter writer=new ClassWriter(0);node.accept(writer);data=writer.toByteArray();classes++;
        }
        JarEntry next=new JarEntry(entry.getName());next.setTime(1790553600000L);output.putNextEntry(next);output.write(data);output.closeEntry();
      }
    }
    if(classes!=1||methods!=5)throw new IllegalStateException("Unexpected patch coverage: "+classes+"/"+methods);
    System.out.println("PATCHED_CLASS="+classes+" GUARDED_METHODS="+methods);
  }
}

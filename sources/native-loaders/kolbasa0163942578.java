// mcdev.su: replacement loader for the owner-authorized ReallyWorld recovery.
// No network, licensing server, HWID, encrypted XML payload or anti-agent checks.
import java.io.InputStream;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.Locale;

public final class kolbasa0163942578 {
    public static native void kolbasa5192370846(int classId, Class<?> target);
    private static final int MAX_NATIVE_BYTES=16*1024*1024;
    private static byte[] bounded(InputStream input) throws Exception {
        byte[] value=input.readNBytes(MAX_NATIVE_BYTES+1);
        if(value.length>MAX_NATIVE_BYTES)throw new SecurityException("Native resource is too large");
        return value;
    }
    private static String digest(byte[] value) throws Exception {
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(value));
    }
    private static Path materialize(String platform, String expected) throws Exception {
        byte[] bytes;
        try(InputStream input=kolbasa0163942578.class.getResourceAsStream("/mcdev/native/"+platform)) {
            if(input==null)throw new UnsatisfiedLinkError("Missing bundled native resource: "+platform);
            bytes=bounded(input);
        }
        if(!digest(bytes).equals(expected))throw new SecurityException("Bundled native checksum mismatch");
        Path root=Path.of("plugins","mcRWResourcePack",".native-cache").toAbsolutePath().normalize();
        Path current=root.getRoot();
        for(Path part:root) {
            current=current.resolve(part);
            if(Files.isSymbolicLink(current))throw new SecurityException("Native cache must not use symbolic links");
        }
        Files.createDirectories(root);
        Path target=root.resolve(expected+"-"+platform);
        if(Files.exists(target,LinkOption.NOFOLLOW_LINKS)) {
            if(!Files.isRegularFile(target,LinkOption.NOFOLLOW_LINKS))throw new SecurityException("Unexpected native cache entry");
            try(InputStream input=Files.newInputStream(target)) {
                if(!digest(bounded(input)).equals(expected))throw new SecurityException("Native cache checksum mismatch");
            }
            return target;
        }
        Path staging=Files.createTempFile(root,"native-",".tmp");
        try {
            Files.write(staging,bytes,StandardOpenOption.TRUNCATE_EXISTING);
            try {Files.move(staging,target,StandardCopyOption.ATOMIC_MOVE);}
            catch(AtomicMoveNotSupportedException unsupported) {Files.move(staging,target);}
        } finally {Files.deleteIfExists(staging);}
        return target;
    }
    static {
        try {
            String arch=System.getProperty("os.arch","").toLowerCase(Locale.ROOT);
            if(!arch.equals("amd64")&&!arch.equals("x86_64"))throw new UnsatisfiedLinkError("ReallyWorld requires x64 Java");
            String os=System.getProperty("os.name","").toLowerCase(Locale.ROOT);
            String platform,expected;
            if(os.contains("win")){platform="x64-windows.dll";expected="f2c3b16178f6c2d54f99c90ab8c0004982f7bd9f7d65ae893a68746dcc285302";}
            else if(os.contains("linux")){platform="x64-linux.so";expected="3c3daff961ea644e0da493f5ca576384595f0a66ac5299a619a61e9d09cb8535";}
            else throw new UnsatisfiedLinkError("ReallyWorld supports Windows x64 and Linux x64");
            // Keep System.load in this unique loader class, hence its plugin class loader.
            System.load(materialize(platform,expected).toString());
        } catch(Exception failure) {
            UnsatisfiedLinkError error=new UnsatisfiedLinkError("Cannot load mcRWResourcePack: "+failure.getMessage());
            error.initCause(failure);throw error;
        }
    }
}

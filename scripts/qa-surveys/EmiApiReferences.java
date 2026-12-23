import com.sun.tools.classfile.ClassFile;
import com.sun.tools.classfile.ConstantPool;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.zip.ZipInputStream;

/** Offline JDK 21 check of JEI API member references. Never loads or executes mod classes. */
class EmiApiReferences {
    record Ref(String owner, String name, String descriptor) {}

    private final Map<String, ClassFile> definitions = new HashMap<>();

    private boolean resolves(String owner, Ref ref) throws Exception {
        var cls = definitions.get(owner);
        if (cls == null && owner.startsWith("java/")) {
            try (var in = ClassLoader.getPlatformClassLoader().getResourceAsStream(owner + ".class")) {
                if (in != null) {
                    cls = ClassFile.read(in);
                    definitions.put(owner, cls);
                }
            }
        }
        if (cls == null) return false;
        var pool = cls.constant_pool;
        for (var field : cls.fields) {
            if (field.getName(pool).equals(ref.name) && field.descriptor.getValue(pool).equals(ref.descriptor))
                return true;
        }
        for (var method : cls.methods) {
            if (method.getName(pool).equals(ref.name) && method.descriptor.getValue(pool).equals(ref.descriptor))
                return true;
        }
        if (ref.name.equals("<init>")) return false;
        for (int i = 0; i < cls.interfaces.length; i++) {
            if (resolves(cls.getInterfaceName(i), ref)) return true;
        }
        return cls.super_class != 0 && resolves(cls.getSuperclassName(), ref);
    }

    private void scan(InputStream data, boolean provider, Set<Ref> refs) throws Exception {
        try (var zip = new ZipInputStream(data)) {
            for (var entry = zip.getNextEntry(); entry != null; entry = zip.getNextEntry()) {
                String name = entry.getName();
                if (name.endsWith(".jar"))
                    scan(new ByteArrayInputStream(zip.readAllBytes()), provider, refs);
                if (!name.endsWith(".class") || (provider && !name.startsWith("mezz/jei/"))) continue;
                byte[] bytes = zip.readAllBytes();
                if (!provider && !new String(bytes, StandardCharsets.ISO_8859_1).contains("mezz/jei/api/")) continue;
                var cls = ClassFile.read(new ByteArrayInputStream(bytes));
                if (provider) {
                    definitions.put(cls.getName(), cls);
                } else {
                    for (var entryInfo : cls.constant_pool.entries()) {
                        if (entryInfo instanceof ConstantPool.CPRefInfo member &&
                                member.getClassName().startsWith("mezz/jei/api/")) {
                            var signature = member.getNameAndTypeInfo();
                            refs.add(new Ref(member.getClassName(), signature.getName(), signature.getType()));
                        }
                    }
                }
            }
        }
    }

    public static void main(String[] args) throws Exception {
        if (args.length < 2) throw new IllegalArgumentException("Expected provider.jar consumer.jar ...");
        var check = new EmiApiReferences();
        check.scan(Files.newInputStream(Path.of(args[0])), true, Set.of());
        if (!check.definitions.containsKey("mezz/jei/api/IModPlugin"))
            throw new IllegalArgumentException("No JEI API in provider");
        int used = 0, total = 0, unresolved = 0;
        for (int i = 1; i < args.length; i++) {
            var file = Path.of(args[i]);
            var refs = new HashSet<Ref>();
            check.scan(Files.newInputStream(file), false, refs);
            if (!refs.isEmpty()) used++;
            total += refs.size();
            for (var ref : refs) {
                if (!check.resolves(ref.owner, ref) && ++unresolved <= 8)
                    System.err.println(file.getFileName() + " missing " + ref);
            }
        }
        System.out.printf("%d/%d consumers, %d JEI API member references, %d unresolved%n",
                used, args.length - 1, total, unresolved);
        if (total == 0 || unresolved > 0) System.exit(1);
    }
}

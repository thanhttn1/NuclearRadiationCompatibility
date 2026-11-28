package me.thanhtnt2.nrcompat.core.guard;

import java.io.IOException;
import java.io.InputStream;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;

public final class TargetShape {
    /** A method that must exist: name plus JVM descriptor. */
    public record Method(String name, String descriptor) {}

    private TargetShape() {}

    /** @return empty when the class has every method, otherwise the first problem found */
    public static String firstProblem(String className, List<Method> required) {
        ClassNode node = read(className);
        if (node == null) return "class not found: " + className;
        Set<String> present = new HashSet<>();
        for (MethodNode method : node.methods) present.add(method.name + method.desc);
        for (Method wanted : required) {
            if (!present.contains(wanted.name() + wanted.descriptor())) return "method changed or missing: " + className + "#" + wanted.name() + wanted.descriptor();
        }
        return "";
    }

    /** True when the raw bytes of a class contain the text. Cheap way to see whether a class refers to another mod. */
    public static boolean referencesText(String className, String needle) {
        byte[] bytes = bytesOf(className);
        if (bytes == null) return false;
        return new String(bytes, java.nio.charset.StandardCharsets.ISO_8859_1).contains(needle);
    }

    private static ClassNode read(String className) {
        byte[] bytes = bytesOf(className);
        if (bytes == null) return null;
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, ClassReader.SKIP_CODE | ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
        return node;
    }

    static byte[] bytesOf(String className) {
        String path = className.replace('.', '/') + ".class";
        for (ClassLoader loader : new ClassLoader[] {TargetShape.class.getClassLoader(), Thread.currentThread().getContextClassLoader()}) {
            if (loader == null) continue;
            try (InputStream in = loader.getResourceAsStream(path)) {
                if (in != null) return in.readAllBytes();
            } catch (IOException ignored) {
                // try the next loader
            }
        }
        return null;
    }
}

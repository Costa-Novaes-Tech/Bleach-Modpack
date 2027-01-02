package com.bleachmod.common;

import org.objectweb.asm.*;

import java.nio.file.*;
import java.util.*;

/**
 * EventBus 6.0.5 names each handler "package.__SimpleClass_method_EventSimpleName", without the outer class.
 * Two nested classes that share all four parts collapse into one handler and the other never runs, without any error.
 */
public final class EventSubscriberNamesRegression {
    private static final String SUBSCRIBE = "Lnet/minecraftforge/eventbus/api/SubscribeEvent;";
    private EventSubscriberNamesRegression() { }

    public static void uniqueHandlerNames() {
        var owners = new TreeMap<String, List<String>>();
        try {
            var root = Path.of(com.bleachmod.Reference.class.getProtectionDomain().getCodeSource().getLocation().toURI());
            try (var files = Files.walk(root)) {
                for (var file : files.filter(p -> p.toString().endsWith(".class")).toList()) read(Files.readAllBytes(file), owners);
            }
        } catch (Exception e) { throw new AssertionError("Could not scan the compiled classes", e); }
        if (owners.size() < 100) throw new AssertionError("Scan found only " + owners.size() + " handlers");
        var clashes = owners.entrySet().stream().filter(e -> e.getValue().size() > 1).toList();
        if (!clashes.isEmpty()) throw new AssertionError("Event handlers that silently replace each other: " + clashes);
    }

    private static void read(byte[] bytes, Map<String, List<String>> owners) {
        var reader = new ClassReader(bytes);
        String owner = reader.getClassName();
        reader.accept(new ClassVisitor(Opcodes.ASM9) {
            private String simple = owner.substring(owner.lastIndexOf('/') + 1);
            private final List<String[]> handlers = new ArrayList<>();
            @Override public void visitInnerClass(String name, String outer, String inner, int access) {
                if (name.equals(owner)) simple = inner == null ? "" : inner;
            }
            @Override public MethodVisitor visitMethod(int access, String name, String desc, String signature, String[] errors) {
                return new MethodVisitor(Opcodes.ASM9) {
                    @Override public AnnotationVisitor visitAnnotation(String type, boolean visible) {
                        if (type.equals(SUBSCRIBE)) handlers.add(new String[]{name, desc});
                        return null;
                    }
                };
            }
            @Override public void visitEnd() {
                String pack = owner.substring(0, owner.lastIndexOf('/'));
                for (var h : handlers) {
                    String event = Type.getArgumentTypes(h[1])[0].getInternalName();
                    event = event.substring(Math.max(event.lastIndexOf('/'), event.lastIndexOf('$')) + 1);
                    owners.computeIfAbsent(pack + ".__" + simple + "_" + h[0] + "_" + event, k -> new ArrayList<>()).add(owner);
                }
            }
        }, ClassReader.SKIP_CODE | ClassReader.SKIP_FRAMES);
    }
}

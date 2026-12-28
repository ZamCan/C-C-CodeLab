package com.zamcan.codelab;

import org.junit.Test;
import java.io.File;
import java.util.List;
import static org.junit.Assert.*;

public class WasiToolchainCommandsTest {
    // Command paths are absolute on the host running the JVM. Spaces must stay
    // in a single argument even when the driver is installed under Program Files.
    private final File root = new File("WASI test tools").getAbsoluteFile();
    private final File clang = new File(root, "clang");
    private final File clangCpp = new File(root, "clang++");
    private final File sysroot = new File(root, "sysroot");
    private final File output = new File(root, "main.wasm");

    @Test public void c17TargetsWasi() {
        CompilerEngine.Request request=new CompilerEngine.Request("main.c","int main(void){return 0;}",CompilerEngine.Language.C);
        File input = new File("main.c");
        List<String> args=WasiToolchainCommands.compile(request,clang,clangCpp,sysroot,input,output);
        assertEquals(clang.getPath(),args.get(0));
        assertTrue(args.contains("--sysroot=" + sysroot.getPath()));
        assertTrue(args.contains("--target=wasm32-wasip1"));
        assertTrue(args.contains("-std=c17"));
        assertEquals(input.getAbsolutePath(),args.get(args.size()-3));
        assertEquals("-o",args.get(args.size()-2));
        assertEquals(output.getPath(),args.get(args.size()-1));
    }
    @Test public void cpp17UsesCxxDriverForLinking() {
        CompilerEngine.Request request=new CompilerEngine.Request("main.cpp","#include <iostream>",CompilerEngine.Language.CPP);
        File input = new File("main.cpp");
        List<String> args=WasiToolchainCommands.compile(request,clang,clangCpp,sysroot,input,output);
        assertEquals(clangCpp.getPath(),args.get(0));
        assertTrue(args.contains("--target=wasm32-wasip1"));
        assertTrue(args.contains("-std=c++17"));
        assertEquals(input.getAbsolutePath(),args.get(args.size()-3));
        assertEquals(output.getPath(),args.get(args.size()-1));
    }
}

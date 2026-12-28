package com.zamcan.codelab;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.stream.Collectors;
public class Export {
    static String enc(String s) {
        StringBuilder b = new StringBuilder("\"");
        for(char c:s.toCharArray()){
            if(c < 32 || c == '"' || c == '\\') b.append(String.format("\\u%04x",(int)c)); else b.append(c);
        }
        return b.append('"').toString();
    }
    static String strings(String[] values) {
        return Arrays.stream(values).map(Export::enc).collect(Collectors.joining(",", "[", "]"));
    }

    static void exportBook(String path) throws IOException {
        try (var writer = new PrintWriter(path, StandardCharsets.UTF_8)) {
            writer.print("[");
            boolean first = true;
            for (boolean cpp : new boolean[]{false, true}) {
                for (var unit : AcademicBook.UNITS) {
                    String asset = unit.asset(cpp);
                    if (asset == null) continue;
                    if (!first) writer.print(",");
                    first = false;
                    String rows = Arrays.stream(unit.rows).map(Export::strings)
                            .collect(Collectors.joining(",", "[", "]"));
                    writer.printf("{\"lang\":\"%s\",\"id\":%s,\"title\":%s,\"asset\":%s,\"stdin\":%s,",
                            cpp ? "cpp" : "c", enc(unit.id), enc(unit.title), enc(asset), enc(unit.sampleInput));
                    writer.printf("\"notes\":%s,\"book\":{\"goal\":%s,\"steps\":%s,\"example\":%s,",
                            enc(unit.definition), enc(unit.objective), strings(unit.method), enc(unit.example));
                    writer.printf("\"headers\":%s,\"rows\":%s,\"takeaway\":%s,\"reference\":%s,",
                            strings(unit.headers), rows, enc(unit.takeaway),
                            enc(AcademicBook.TITLE + " · " + AcademicBook.AUTHOR + " · " + unit.reference()));
                    writer.printf("\"quiz\":%s,\"options\":%s,\"answer\":%d,\"feedback\":%s,\"exam\":%s,\"model\":%s}}",
                            enc(unit.quiz), strings(unit.options), unit.correct,
                            enc(unit.quizFeedback), enc(unit.exam), enc(unit.model));
                }
            }
            writer.print("]");
            if (writer.checkError()) throw new IOException("Could not export book labs");
        }
    }

    public static void main(String[] args) throws Exception {
        exportBook(args[1]);
        try (var writer=new PrintWriter(args[0],StandardCharsets.UTF_8)) {
            writer.print("[");
            int n=0;
            for(boolean cpp:new boolean[]{false,true}) {
                for(Lesson lesson:Curriculum.lessons(cpp)) {
                    if(n++>0) writer.print(",");
                    writer.printf("{\"lang\":\"%s\",\"title\":%s,\"notes\":%s,\"code\":%s,\"task\":%s,\"question\":%s,\"answer\":%d,\"why\":%s,\"choices\":[",cpp?"cpp":"c",enc(lesson.title),enc(lesson.explanation),enc(lesson.code),enc(lesson.challenge),enc(lesson.question),lesson.answer,enc(lesson.feedback));
                    int j=0;
                    for(String option:lesson.options) writer.print((j++>0?",":"")+enc(option));
                    writer.println("]}");
                }
            }
            if(n!=20) throw new IllegalStateException("Check lesson count");
            writer.print("]");
        }
    }
}

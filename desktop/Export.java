import com.zamcan.codelab.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
public class Export {
    static String enc(String s) {
        StringBuilder b = new StringBuilder("\"");
        for(char c:s.toCharArray()){
            if(c < 32 || c == '"' || c == '\\') b.append(String.format("\\u%04x",(int)c)); else b.append(c);
        }
        return b.append('"').toString();
    }
    public static void main(String[] args) throws Exception {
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

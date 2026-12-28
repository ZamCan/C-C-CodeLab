package com.zamcan.codelab;

import java.io.File;
import java.util.HashSet;
import java.util.Set;
import org.junit.Test;
import static org.junit.Assert.*;

public class AcademicBookTest {
    @Test public void allThreeTopicsHaveContinuousContentPageCoverage() {
        assertEquals(3, AcademicBook.CHAPTERS.length);
        int page=6;
        int chapter=1;
        Set<String> ids=new HashSet<>();
        for(AcademicBook.Unit unit:AcademicBook.UNITS){
            assertTrue(ids.add(unit.id));
            assertEquals(page,unit.firstPage);
            assertTrue(unit.lastPage>=unit.firstPage);
            assertTrue(unit.chapter==chapter||unit.chapter==chapter+1);
            chapter=unit.chapter;
            if(unit.firstPage==57)assertEquals(2,chapter);
            if(unit.firstPage==101)assertEquals(3,chapter);
            page=unit.lastPage+1;
            assertFalse(unit.reference().isEmpty());
            assertFalse(unit.objective.trim().isEmpty());
            assertFalse(unit.definition.trim().isEmpty());
            assertEquals(3,unit.method.length);
            assertTrue(unit.rows.length>=2);
            for(String[] row:unit.rows)assertEquals(unit.headers.length,row.length);
            assertFalse(unit.example.isEmpty());
            assertFalse(unit.takeaway.isEmpty());
            assertTrue(unit.correct>=0&&unit.correct<unit.options.length);
            assertEquals(3,new HashSet<>(java.util.Arrays.asList(unit.options)).size());
            assertFalse(unit.quizFeedback.trim().isEmpty());
            assertTrue(unit.exam.contains("marks"));
            assertFalse(unit.model.trim().isEmpty());
        }
        assertEquals(3,chapter);
        assertEquals(163,page); // 163 is closing/attribution page, not content.
        assertEquals(17,ids.size());
    }

    @Test public void everyFoundationLessonPointsToExistingBookSections() {
        for(boolean cpp:new boolean[]{false,true})
            for(LessonScript.Lesson lesson:LessonScript.lessons(cpp)){
                String[] links=AcademicBook.linksForLesson(lesson.id());
                assertTrue(lesson.id(),links.length>0);
                for(String id:links)assertNotNull(id,AcademicBook.find(id));
            }
    }

    @Test public void executableSamplesAreRealBundledAssetsAndInputIsExplicit() {
        File assets=new File("src/main/assets");
        if(!assets.isDirectory())assets=new File("app/src/main/assets");
        Set<String> paths=new HashSet<>();
        for(AcademicBook.Unit unit:AcademicBook.UNITS)
            for(boolean cpp:new boolean[]{false,true}){
                String path=unit.asset(cpp);
                if(path!=null){
                    assertNotNull(unit.id,unit.sampleInput);
                    paths.add(path);
                    assertTrue(path,new File(assets,path).isFile());
                }
            }
        assertEquals(27,paths.size());
        assertNull(AcademicBook.find("language-generations").asset(false));
        assertNull(AcademicBook.find("oop").asset(false));
        assertNotNull(AcademicBook.find("oop").asset(true));
    }
}

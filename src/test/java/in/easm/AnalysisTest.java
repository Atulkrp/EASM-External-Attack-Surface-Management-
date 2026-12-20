package in.easm;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class AnalysisTest {
    @Test void scope() {
        var a=Analysis.sample(true).getFirst();
        a.check("example.test");
        assertThrows(IllegalArgumentException.class,()->a.check("ample.test"));
        assertThrows(IllegalArgumentException.class,()->a.check("au.bank.in"));
    }
    @Test void classification() {
        assertEquals("UAT",Analysis.environment("uat2-cards.example.test"));
        assertEquals("Production",Analysis.environment("prod.example.test"));
        assertEquals("Unclassified",Analysis.environment("archive.example.test"));
    }
    @Test void changes() {
        var baseline=Analysis.sample(false);
        assertTrue(Analysis.diff(baseline,baseline).isEmpty());
        assertEquals(3,Analysis.diff(baseline,Analysis.sample(true)).size());
    }
    @Test void matches() {
        var old=Analysis.rank(Analysis.sample(false));
        var now=Analysis.rank(Analysis.sample(true));
        assertEquals(1,old.stream().filter(f->f.status().equals("Version match")).count());
        assertEquals(2,now.stream().filter(f->f.status().equals("Version match")).count());
        assertTrue(now.stream().allMatch(f->f.score()>=0 && f.score()<=100));
    }
}

package in.easm;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties="easm.inbox=")
@ActiveProfiles("demo")
@org.springframework.test.context.TestExecutionListeners(
    org.springframework.test.context.support.DependencyInjectionTestExecutionListener.class)
class SnapshotTest {
    @Autowired Easm app;

    @Test void importHistoryAndValidation() {
        var current=Analysis.sample(true);
        app.save(current,"analyst");
        assertEquals(2,((List<?>)app.overview().get("history")).size());
        assertThrows(ResponseStatusException.class,
            ()->app.save(List.of(current.getFirst(),current.getFirst()),"analyst"));
        assertThrows(ResponseStatusException.class,()->app.save(List.of(),"analyst"));
        var id=((Easm.Point)((List<?>)app.overview().get("history")).getFirst()).sid();
        var item=new Easm.Review(id,current.getFirst().host(),"Investigating","Review opened");
        app.review(item,()->"analyst");
        assertEquals(1,((List<?>)app.overview().get("reviews")).size());
        assertThrows(ResponseStatusException.class,()->app.review(new Easm.Review(id,"other","Confirmed","bad host"),()->"analyst"));
        app.save(Analysis.sample(false),"analyst");
        assertThrows(ResponseStatusException.class,()->app.review(item,()->"analyst"));
        var result=app.overview();
        assertEquals(3,((List<?>)result.get("history")).size());
        assertEquals(3,((List<?>)result.get("changes")).size());
    }
}



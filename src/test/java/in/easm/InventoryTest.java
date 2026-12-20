package in.easm;

import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;
import static org.junit.jupiter.api.Assertions.*;

class InventoryTest {
    private final JsonMapper mapper=new JsonMapper();
    private final String scope="example.test";
    private final List<Analysis.Asset> assets=Analysis.sample(true);

    @Test void provenanceAndScope() {
        var batch=new Inventory("Test export","TEST-01",Instant.EPOCH,assets);
        String json=mapper.writeValueAsString(batch);
        assertEquals(batch,Inventory.parse(mapper,json,false,scope));
        assertThrows(IllegalArgumentException.class,()->Inventory.parse(mapper,json,false,"other.test"));
        assertThrows(IllegalArgumentException.class,()->Inventory.parse(mapper,json.replace("TEST-01",""),false,scope));
        assertThrows(IllegalArgumentException.class,()->Inventory.parse(mapper,mapper.writeValueAsString(assets),false,scope));
    }

    @Test void rejectFutureEvidence() {
        String json=mapper.writeValueAsString(new Inventory("Test export","TEST-02",Instant.now().plusSeconds(3600),assets));
        assertThrows(IllegalArgumentException.class,()->Inventory.parse(mapper,json,false,scope));
    }

    @Test void sharedVendorReach() {
        assertEquals(3,Analysis.rank(assets).stream().filter(f->f.asset().vendor().equals("Cloudline"))
            .filter(f->f.reach()==3).count());
    }
}

package in.easm;

import java.time.Instant;
import java.util.*;
import tools.jackson.databind.json.JsonMapper;

record Inventory(String source, String approvalReference, Instant collectedAt, List<Analysis.Asset> assets) {
    static Inventory parse(JsonMapper mapper,String input,boolean demo,String scope) {
        if(input==null || input.length()>1000000) throw new IllegalArgumentException();
        var root=mapper.readTree(input);
        if(demo) return new Inventory("Demo","Synthetic",Instant.EPOCH,
                Arrays.asList(mapper.treeToValue(root,Analysis.Asset[].class)));
        var rows=root.path("assets");
        if(!rows.isArray() || rows.size()==0 || rows.size()>500) throw new IllegalArgumentException();
        for(String field:List.of("source","approvalReference","collectedAt"))
            if(!root.path(field).isString()) throw new IllegalArgumentException();
        for(var row:rows) {
            for(var field:Analysis.Asset.class.getRecordComponents()) {
                var value=row.path(field.getName());
                Class<?> type=field.getType();
                if(type==String.class ? !value.isString() :
                   type==boolean.class ? !value.isBoolean() :
                   type==int.class ? !value.isIntegralNumber() : !value.isNumber())
                    throw new IllegalArgumentException();
            }
        }
        Inventory batch=mapper.treeToValue(root,Inventory.class);
        if(batch.collectedAt==null || batch.collectedAt.isAfter(Instant.now()) ||
           batch.source.isBlank() || batch.approvalReference.isBlank() ||
           batch.source.length()>160 || batch.approvalReference.length()>160)
            throw new IllegalArgumentException();
        Set<String> hosts=new HashSet<>();
        for(var asset:batch.assets) {
            asset.check(scope);
            if(!hosts.add(asset.host())) throw new IllegalArgumentException();
        }
        return batch;
    }
}

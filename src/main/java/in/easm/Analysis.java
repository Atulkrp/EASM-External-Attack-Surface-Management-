package in.easm;

import java.util.*;
import java.util.stream.Collectors;

final class Analysis {
    record Asset(String host,String service,String infrastructure,String certificate,String api,
                 boolean documented,String vendor,String software,String version,String advisory,
                 String affectedVersion,double cvss,double epss,boolean kev,boolean known,
                 boolean external,int criticality,String evidence,int confidence,String owner) {
        void check(String scope) {
            if(!(host.equals(scope)||host.endsWith("."+scope)) || host.length()>253 ||
                !host.matches("([a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?\\.)+[a-z]{2,63}"))
                throw new IllegalArgumentException();
            for(String v:List.of(service,infrastructure,certificate,api,vendor,software,version,advisory,
                affectedVersion,evidence,owner)) if(v.length()>500) throw new IllegalArgumentException();
            if(service.isBlank() || evidence.isBlank() || owner.isBlank() || confidence<0 || confidence>100 ||
                criticality<1 || criticality>5 || !(cvss>=0 && cvss<=10 && epss>=0 && epss<=1) ||
                (!advisory.isBlank() && (software.isBlank() || affectedVersion.isBlank())))
                throw new IllegalArgumentException();
        }
    }

    // One-nearest-neighbour classifier using character trigrams of environment labels.
    static final Map<String,String> TRAIN=Map.of("prod","Production","production","Production",
        "uat","UAT","acceptance","UAT","qa","QA","dev","Development",
        "development","Development","test","Testing","testing","Testing","sandbox","Sandbox");

    static Set<String> grams(String word) {
        String s="^"+word+"$";
        Set<String> result=new HashSet<>();
        for(int i=0;i+3<=s.length();i++) result.add(s.substring(i,i+3));
        return result;
    }

    static String environment(String host) {
        String result="Unclassified";
        double best=0.54;
        for(String part:host.replaceFirst("[.]?(example[.]test|au[.]bank[.]in)$","").split("[.0-9-]+")) {
            var tokens=grams(part);
            for(var entry:new TreeMap<>(TRAIN).entrySet()) {
                var ref=grams(entry.getKey());
                double size=tokens.size()+ref.size();
                ref.retainAll(tokens);
                double similarity=2.0*ref.size()/size;
                if(similarity>best) { best=similarity; result=entry.getValue(); }
            }
        }
        return result;
    }

    record Finding(Asset asset,String environment,String status,int score,String fix,int reach,String rationale) {}

    static List<Finding> rank(List<Asset> assets) {
        var reachByVendor=assets.stream().collect(Collectors.groupingBy(
            a->a.vendor.trim().toLowerCase(Locale.ROOT),Collectors.counting()));
        return assets.stream().map(a->{
            String env=environment(a.host);
            boolean candidate=!a.advisory.isBlank() && !a.version.isBlank() &&
                a.version.trim().equalsIgnoreCase(a.affectedVersion.trim());
            int reach=a.vendor.isBlank()?0:reachByVendor.get(a.vendor.trim().toLowerCase(Locale.ROOT)).intValue();
            int exposure=a.external?15:0;
            int business=a.criticality*4;
            int context=(a.known?0:8)+(!a.api.isBlank()&&!a.documented?7:0)+
                (a.external&&!Set.of("Production","Unclassified").contains(env)?10:0);
            int threat=candidate?(int)Math.round(2*a.cvss+8*a.epss+(a.kev?7:0)):0;
            int dependency=Math.min(5,reach*2);
            int score=(int)Math.round((exposure+business+context+threat+dependency)*(0.5+a.confidence/200.0));
            String reason="Exposure "+exposure+" + business "+business+" + context "+context+
                " + advisory "+threat+" + dependency "+dependency+" · weighted by evidence confidence";
            return new Finding(a,env,candidate?"Version match":a.advisory.isBlank()?"No advisory":"Review version",
                score,candidate?"Verify package and patch status with owner. Check vendor fix.":
                !a.known?"Confirm ownership and register or retire this service.":
                !a.api.isBlank()&&!a.documented?"Document API and review access policy.":
                "Review access and confirm vendor controls.",reach,reason);
        }).sorted(Comparator.comparingInt(Finding::score).reversed()).toList();
    }

    static List<String> diff(List<Asset> previous,List<Asset> current) {
        var old=previous.stream().collect(Collectors.toMap(Asset::host,a->a));
        List<String> changes=new ArrayList<>();
        for(var a:current) {
            var b=old.remove(a.host);
            if(b==null) { changes.add(a.host+" · Added"); continue; }
            for(var field:Asset.class.getRecordComponents()) try {
                var x=field.getAccessor().invoke(b);
                var y=field.getAccessor().invoke(a);
                if(!x.equals(y)) changes.add(a.host+" · "+field.getName()+" · "+x+" → "+y);
            } catch(ReflectiveOperationException e) { throw new IllegalStateException(e); }
        }
        old.keySet().forEach(h->changes.add(h+" · Missing from snapshot"));
        return changes;
    }

    static List<Asset> sample(boolean next) {
        var result=new ArrayList<Asset>();
        String[] names={"prod-pay","uat-cards","prod-portal","qa-mobile","dev-ledger","sandbox-id","test-reports","archive"};
        for(int i=0;i<(next?8:7);i++) {
            String v=i==0&&!next?"1.1":"1.2";
            result.add(new Asset(names[i]+".example.test",
                List.of("Payments","Cards","Customer portal","Mobile banking","Ledger","Identity","Reporting","Archive").get(i),
                "192.0.2."+(10+i)+" · AS64496 · TCP 443 · TLS 1.3",i==2&&next?"Demo CA #209":"Demo CA #10"+i,
                i>5?"":List.of("REST v2 /pay · OAuth","GraphQL /cards · session","REST v1 /accounts · OAuth",
                    "SOAP v1 /mobile · token","REST v3 /entries · mTLS","REST v1 /identity · OAuth").get(i),
                i!=1&&i!=4,List.of("Orbit Pay","Cloudline","Cloudline","Vector ID","Orbit Pay","Vector ID","Cloudline","").get(i),
                i<2?"Demo Gateway":"Example Web",v,i<2?"DEMO-2026-01":"","1.2",i<2?9.1:0,i<2?.75:0,i==0,
                i!=1&&i!=7,i!=4&&i!=6,5-i%5,"Synthetic inventory / record "+(100+i),96-i*5,
                i<2?"Payments team":"Platform team"));
        }
        return result;
    }
}


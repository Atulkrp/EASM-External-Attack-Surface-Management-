package in.easm;

import java.util.*;
import java.nio.file.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.*;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.*;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import tools.jackson.databind.json.JsonMapper;

@SpringBootApplication
@EnableScheduling
@RestController
public class Easm {
    public static void main(String[] args) { SpringApplication.run(Easm.class,args); }

    @Bean
    InMemoryUserDetailsManager accounts(@Value("${easm.password}") String password) {
        if(password.length()<12) throw new IllegalArgumentException("Set EASM_PASSWORD to at least 12 characters");
        return new InMemoryUserDetailsManager(User.withUsername("analyst")
            .password("{bcrypt}"+new BCryptPasswordEncoder().encode(password)).roles("ANALYST").build());
    }

    @Bean
    SecurityFilterChain security(HttpSecurity http) throws Exception {
        return http.authorizeHttpRequests(a->a.requestMatchers("/login.html","/style.css","/reference.png","/token","/error").permitAll()
            .anyRequest().authenticated())
            .formLogin(f->f.loginPage("/login.html").loginProcessingUrl("/login")
                .defaultSuccessUrl("/dashboard.html",true).failureUrl("/login.html?error").permitAll())
            .logout(l->l.logoutSuccessUrl("/login.html")).build();
    }

    @GetMapping("/")
    void home(jakarta.servlet.http.HttpServletResponse response) throws java.io.IOException {
        response.sendRedirect("/dashboard.html");
    }

    @GetMapping("/token")
    Map<String,String> token(CsrfToken t) { return Map.of("token",t.getToken()); }

    private final JdbcTemplate db;
    private final JsonMapper json;
    @Value("${easm.demo}") boolean demo;
    @Value("${easm.scope}") String scope;
    @Value("${easm.inbox}") String inbox;
    volatile String monitor="Idle";

    Easm(JdbcTemplate db, JsonMapper json) { this.db=db; this.json=json; }

    @Bean
    ApplicationRunner startDemo() {
        return args -> {
            if(demo && latest()==null) {
                save(Analysis.sample(false),"demo");
                save(Analysis.sample(true),"demo");
            }
        };
    }

    private String table() { return demo ? "demo_snapshots" : "snapshots"; }

    String latest() {
        return db.queryForList("SELECT payload FROM "+table()+" ORDER BY id DESC LIMIT 1",String.class)
            .stream().findFirst().orElse(null);
    }

    void save(List<Analysis.Asset> data,String actor) {
        if(!demo) throw new IllegalStateException();
        ingest(json.writeValueAsString(data),actor);
    }

    synchronized void ingest(String input,String actor) {
        Inventory batch;
        try {
            batch=Inventory.parse(json,input,demo,scope);
        } catch(RuntimeException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }
        var data=batch.assets();
        try {
            if(data==null || data.isEmpty() || data.size()>500) throw new IllegalArgumentException();
            Set<String> hosts=new HashSet<>();
            for(var a:data) {
                a.check(scope);
                if(!hosts.add(a.host())) throw new IllegalArgumentException();
            }
            var sorted=data.stream().sorted(Comparator.comparing(Analysis.Asset::host)).toList();
            String payload=json.writeValueAsString(demo ? sorted :
                new Inventory(batch.source(),batch.approvalReference(),batch.collectedAt(),sorted));
            if(payload.length()>500000) throw new IllegalArgumentException();
            String last=latest();
            if(payload.equals(last)) return;
            if(!demo && last!=null && !batch.collectedAt().isAfter(json.readValue(last,Inventory.class).collectedAt()))
                throw new ResponseStatusException(HttpStatus.CONFLICT);
            db.update("INSERT INTO "+table()+"(actor,payload) VALUES (?,?)",actor,payload);
        } catch(IllegalArgumentException | NullPointerException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }
    }

    @Scheduled(fixedDelayString="${EASM_INTERVAL_MS:60000}")
    void refresh() {
        if(inbox.isBlank()) return;
        try {
            Path file=Path.of(inbox);
            if(Files.size(file)>1000000) throw new IllegalArgumentException();
            ingest(Files.readString(file),"scheduler");
            monitor="Checked "+java.time.Instant.now();
        } catch(Exception e) { monitor="Import failed · check configured file"; }
    }

    @PostMapping("/api/snapshot")
    void upload(@RequestBody String data,java.security.Principal user) { ingest(data,user.getName()); }


    record Review(long snapshotId,String host,String state,String note) {}
    record Decision(long snapshotId,String host,String state,String note,String actor,String recorded) {}
    record Point(long sid,String stamp,String author,int services,int peak,int shadow) {}

    @PostMapping("/api/reviews")
    synchronized void review(@RequestBody Review review, java.security.Principal principal) {
        if(review.state()==null || !Set.of("Investigating","Confirmed","False positive","Remediated","Reopened").contains(review.state())
            || review.note()==null || review.note().isBlank() || review.note().length()>500)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        Long latestId=db.queryForObject("SELECT MAX(id) FROM "+table(),Long.class);
        if(latestId==null || latestId!=review.snapshotId())
            throw new ResponseStatusException(HttpStatus.CONFLICT);
        var assets=read(List.of(latest()),0);
        if(assets.stream().noneMatch(a->a.host().equals(review.host())))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        db.update("INSERT INTO reviews(workspace,snapshot_id,host,actor,state,note) VALUES (?,?,?,?,?,?)",
            table(),latestId,review.host(),principal.getName(),review.state(),review.note().trim());
    }

    @GetMapping("/api/overview")
    synchronized Map<String,Object> overview() {
        var rows=db.queryForList("SELECT id,recorded,actor,payload FROM "+table()+" ORDER BY id DESC LIMIT 30");
        List<Point> history=new ArrayList<>();
        List<Analysis.Asset> now=List.of(),before=List.of();
        List<Analysis.Finding> findings=List.of();
        var provenance=new HashMap<String,Object>();
        for(var row:rows) {
            var payload=(String)row.get("payload");
            var assets=read(List.of(payload),0);
            var ranked=Analysis.rank(assets);
            if(history.isEmpty()) {
                now=assets;
                findings=ranked;
                if(!demo) {
                    var batch=json.readValue(payload,Inventory.class);
                    provenance.put("source",batch.source());
                    provenance.put("approvalReference",batch.approvalReference());
                    provenance.put("collectedAt",batch.collectedAt());
                }
            } else if(history.size()==1) before=assets;
            history.add(new Point(((Number)row.get("id")).longValue(),row.get("recorded").toString(),
                row.get("actor").toString(),assets.size(),ranked.isEmpty()?0:ranked.getFirst().score(),
                (int)assets.stream().filter(a->!a.known()).count()));
        }
        var decisions=db.query("SELECT * FROM reviews WHERE workspace=? ORDER BY id DESC LIMIT 500",
            (rs,i)->new Decision(rs.getLong("snapshot_id"),rs.getString("host"),rs.getString("state"),
                rs.getString("note"),rs.getString("actor"),rs.getTimestamp("recorded").toInstant().toString()),table());
        return Map.of("provenance",provenance,"demo",demo,"scope",scope,"history",history,"monitor",monitor,
            "assets",now,"findings",findings,"changes",Analysis.diff(before,now),"reviews",decisions);
    }

    List<Analysis.Asset> read(List<String> rows,int i) {
        if(rows.size()<=i) return List.of();
        if(!demo) return json.readValue(rows.get(i),Inventory.class).assets();
        return Arrays.asList(json.readValue(rows.get(i),Analysis.Asset[].class));
    }
}

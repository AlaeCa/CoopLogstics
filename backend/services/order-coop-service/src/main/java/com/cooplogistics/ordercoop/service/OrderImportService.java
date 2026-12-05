package com.cooplogistics.ordercoop.service;

import com.cooplogistics.ordercoop.dto.*;
import com.cooplogistics.ordercoop.security.CooperativeAuthorizationService;
import com.cooplogistics.ordercoop.exception.ApiException;
import jakarta.validation.Validator;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.security.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

@Service
public class OrderImportService {
    private final OrderImportReader reader;
    private final CommandeService orders;
    private final CooperativeAuthorizationService auth;
    private final JdbcTemplate db;
    private final Validator validator;
    public OrderImportService(OrderImportReader reader,CommandeService orders,CooperativeAuthorizationService auth,JdbcTemplate db,Validator validator){
        this.reader=reader;this.orders=orders;this.auth=auth;this.db=db;this.validator=validator;
    }
    public record Result(String key,long commandeId,boolean created){}
    @Transactional
    public List<Result> run(String format,byte[] bytes) {
        auth.requireRole("MEMBRE_COOP","ADMIN_COOP");
        long coop=auth.requireCooperative(null);
        var groups=new TreeMap<String,List<OrderImportReader.Row>>();
        for(var r:reader.read(format,bytes)) {
            String key=r.cells().get(0);
            if(!key.matches("[A-Za-z0-9._-]{1,80}")) throw ApiException.badRequest("Ligne "+r.line()+" : identifiant commande invalide");
            groups.computeIfAbsent(key,k->new ArrayList<>()).add(r);
        }
        List<Result> results=new ArrayList<>();
        for(var group:groups.entrySet()) results.add(importGroup(coop,group.getKey(),group.getValue()));
        return results;
    }
    private Result importGroup(long coop,String key,List<OrderImportReader.Row> rows){
        var first=rows.get(0);
        var items=new TreeMap<String,ColisRequest>();
        MessageDigest digest;
        try{digest=MessageDigest.getInstance("SHA-256");}catch(NoSuchAlgorithmException e){throw new IllegalStateException(e);}
        rows.sort(Comparator.comparing(row->row.cells().get(1)));
        for(var row:rows){
            var v=row.cells();
            try {
                var item=new ColisRequest(v.get(4),new BigDecimal(v.get(5)),new BigDecimal(v.get(6)),flag(v.get(7)),flag(v.get(8)),null);
                if(!v.subList(2,4).equals(first.cells().subList(2,4)) || !v.get(1).matches("[A-Za-z0-9._-]{1,80}")
                    || !validator.validate(item).isEmpty() || items.putIfAbsent(v.get(1),item)!=null) throw new IllegalArgumentException();
                for(String s:v){digest.update((s.length()+":"+s).getBytes(StandardCharsets.UTF_8));}
            }catch(IllegalArgumentException e){throw ApiException.badRequest("Ligne "+row.line()+" : colis, doublon ou adresses incohérentes");}
        }
        String hash=HexFormat.of().formatHex(digest.digest());
        int inserted=db.update("insert into commande_import(cooperative_id,external_key,fingerprint) values(?,?,?) on conflict do nothing",coop,key,hash);
        if(inserted==0){
            var existing=db.queryForMap("select commande_id,fingerprint from commande_import where cooperative_id=? and external_key=?",coop,key);
            if(!hash.equals(existing.get("fingerprint"))) throw ApiException.conflict("Ligne "+first.line()+" : référence importée avec un contenu différent");
            return new Result(key,((Number)existing.get("commande_id")).longValue(),false);
        }
        try{
            var req=new CommandeRequest(coop,Long.valueOf(first.cells().get(2)),Long.valueOf(first.cells().get(3)),null,List.copyOf(items.values()));
            if(!validator.validate(req).isEmpty()) throw new IllegalArgumentException();
            long id=orders.create(req).id();
            db.update("update commande_import set commande_id=? where cooperative_id=? and external_key=?",id,coop,key);
            return new Result(key,id,true);
        }catch(ApiException e){throw new ApiException(e.status(),"Ligne "+first.line()+" : "+e.getMessage());}
        catch(IllegalArgumentException e){throw ApiException.badRequest("Ligne "+first.line()+" : commande invalide");}
    }
    private boolean flag(String s){if("true".equals(s))return true;if("false".equals(s))return false;throw new IllegalArgumentException();}
}

package com.cooplogistics.ordercoop.service;

import java.math.BigDecimal;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;
import com.cooplogistics.ordercoop.exception.ApiException;

@Service @Transactional(readOnly=true,isolation=Isolation.REPEATABLE_READ)
public class FinanceConsultation {
    private final CooperativeDossier dossier;
    private final JdbcTemplate db;
    public FinanceConsultation(CooperativeDossier dossier,JdbcTemplate db){this.dossier=dossier;this.db=db;}
    private static final String LATEST="""
        select distinct on(source_id) source_id,revision,amount,currency,tournee_id from order_finalized_share
        where cooperative_id=? order by source_id,revision desc
        """;
    public record Total(String devise,BigDecimal montant){}
    public record Summary(long commandes,List<Total> partsFinalisees){}
    public Summary summary(Long coop){
        long tenant=dossier.scope(coop);
        return new Summary(db.queryForObject("select count(*) from commande where cooperative_id=?",Long.class,tenant),
            db.query("select currency,sum(amount) from ("+LATEST+") s group by currency order by currency",
                (r,i)->new Total(r.getString(1),r.getBigDecimal(2)),tenant));
    }
    public record Preview(String source,long revision,String devise,BigDecimal montant,List<BillingPreview.Line> commandes){}
    public Preview preview(Long coop,long route){
        long tenant=dossier.scope(coop);
        var shares=db.query("select * from ("+LATEST+") s where tournee_id=?",
            (r,i)->new Preview(r.getString("source_id"),r.getLong("revision"),r.getString("currency"),r.getBigDecimal("amount"),List.of()),tenant,route);
        if(shares.isEmpty())throw ApiException.notFound("Part finalisée");
        if(shares.size()!=1)throw ApiException.conflict("Plusieurs parts distinctes à rapprocher");
        var s=shares.getFirst();
        if(!"MAD".equals(s.devise()) || s.montant().stripTrailingZeros().scale()>2)throw ApiException.conflict("Seule une part MAD au centime peut être prévisualisée");
        Map<Long,BigDecimal> weights=new TreeMap<>();
        db.query("""
            select c.id,c.poids_total,f.id from commande c join order_tracking t on t.commande_id=c.id
            left join facture f on f.commande_id=c.id where c.cooperative_id=? and t.tournee_id=?
            """,r->{if(r.getObject(3)!=null)throw ApiException.conflict("Commande déjà facturée");
                weights.put(r.getLong(1),r.getBigDecimal(2));},tenant,route);
        return new Preview(s.source(),s.revision(),s.devise(),s.montant(),BillingPreview.split(s.montant(),weights));
    }
}

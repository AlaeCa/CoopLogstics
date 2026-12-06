package com.cooplogistics.ordercoop.service;

import java.io.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.*;
import com.cooplogistics.ordercoop.exception.ApiException;

@Component
@Transactional(propagation=Propagation.MANDATORY)
public class LocalDocumentStore implements JustificatifStorage {
    private final JdbcTemplate db;
    public LocalDocumentStore(JdbcTemplate db){this.db=db;}
    public void put(Key key,InputStream content,long length){
        try{
            byte[] bytes=content.readNBytes(1048577);
            if(bytes.length!=length || length>1048576)throw ApiException.badRequest("Taille invalide");
            int count=db.update("""
                insert into justificatif_objet(id,contenu) select id,? from justificatif
                where id=? and cooperative_id=? and reclamation_id=?
                """,bytes,key.objectId(),key.cooperativeId(),key.reclamationId());
            if(count!=1)throw ApiException.notFound("Justificatif");
        }catch(IOException e){throw new UncheckedIOException(e);}
    }
    public InputStream open(Key key){
        var bytes=db.query("""
            select o.contenu from justificatif_objet o join justificatif j on j.id=o.id
            where j.id=? and j.cooperative_id=? and j.reclamation_id=?
            """,(r,i)->r.getBytes(1),key.objectId(),key.cooperativeId(),key.reclamationId());
        return new ByteArrayInputStream(bytes.stream().findFirst().orElseThrow(()->ApiException.notFound("Justificatif")));
    }
}

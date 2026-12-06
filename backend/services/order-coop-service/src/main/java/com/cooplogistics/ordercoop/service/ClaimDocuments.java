package com.cooplogistics.ordercoop.service;

import com.cooplogistics.ordercoop.exception.ApiException;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import javax.imageio.ImageIO;
import javax.imageio.stream.MemoryCacheImageInputStream;
import org.apache.pdfbox.Loader;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
public class ClaimDocuments {
    private final JdbcTemplate db;
    private final CooperativeDossier dossier;
    private final JustificatifStorage storage;
    public ClaimDocuments(JdbcTemplate db,CooperativeDossier dossier,JustificatifStorage storage){
        this.db=db;this.dossier=dossier;this.storage=storage;
    }
    public record Info(UUID id,String type,int taille){}
    public record File(Info info,byte[] bytes){}
    private long tenant(Long coop,long claim){long owner=dossier.scope(coop);dossier.claim(owner,claim);return owner;}
    @Transactional public Info upload(Long coop,long claim,MultipartFile file) throws IOException {
        long owner=tenant(coop,claim);
        if(file.isEmpty() || file.getSize()>1048576)throw ApiException.badRequest("Limite 1 Mio");
        byte[] bytes=file.getBytes();
        String type=detect(bytes);
        UUID id=UUID.randomUUID();
        db.update("insert into justificatif(id,reclamation_id,cooperative_id,media_type,taille) values(?,?,?,?,?)",id,claim,owner,type,bytes.length);
        storage.put(new JustificatifStorage.Key(owner,claim,id),new ByteArrayInputStream(bytes),bytes.length);
        return new Info(id,type,bytes.length);
    }
    @Transactional(readOnly=true) public List<Info> list(Long coop,long claim){
        long owner=tenant(coop,claim);
        return db.query("select id,media_type,taille from justificatif where reclamation_id=? and cooperative_id=? order by date_depot,id",
            (r,i)->new Info(r.getObject(1,UUID.class),r.getString(2),r.getInt(3)),claim,owner);
    }
    @Transactional(readOnly=true) public File download(Long coop,long claim,UUID id) throws IOException {
        long owner=tenant(coop,claim);
        Info info=db.query("select media_type,taille from justificatif where id=? and reclamation_id=? and cooperative_id=?",
            (r,i)->new Info(id,r.getString(1),r.getInt(2)),id,claim,owner).stream().findFirst().orElseThrow(()->ApiException.notFound("Justificatif"));
        try(var input=storage.open(new JustificatifStorage.Key(owner,claim,id))){return new File(info,input.readAllBytes());}
    }
    static String detect(byte[] data){
        try{
            if(data.length>=5 && new String(data,0,5,StandardCharsets.US_ASCII).equals("%PDF-")){
                try(var pdf=Loader.loadPDF(data)){
                    if(pdf.isEncrypted() || pdf.getNumberOfPages()<1 || pdf.getNumberOfPages()>100)throw invalid();
                    return "application/pdf";
                }
            }
            try(var stream=new MemoryCacheImageInputStream(new ByteArrayInputStream(data))){
                var readers=ImageIO.getImageReaders(stream);
                if(!readers.hasNext())throw invalid();
                var image=readers.next();
                try{
                    String format=image.getFormatName().toLowerCase(Locale.ROOT);
                    if(!Set.of("png","jpeg").contains(format))throw invalid();
                    image.setInput(stream,true,true);
                    if((long)image.getWidth(0)*image.getHeight(0)>8000000)throw invalid();
                    image.read(0);
                    return "image/"+format;
                }finally{image.dispose();}
            }
        }catch(IOException|RuntimeException e){throw invalid();}
    }
    private static ApiException invalid(){return ApiException.badRequest("Un PDF, JPEG ou PNG lisible est requis");}
}

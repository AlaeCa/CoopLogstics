package com.cooplogistics.ordercoop.controller;

import com.cooplogistics.ordercoop.service.*;
import com.cooplogistics.ordercoop.exception.ApiException;
import java.io.IOException;
import java.util.*;
import org.springframework.http.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import tools.jackson.databind.JsonNode;

@RestController @RequestMapping("/api")
public class DocumentController {
    private final ClaimDocuments docs;
    private final FinanceConsultation finance;
    private final CooperativeDossier dossier;
    private final DeliveryDocuments delivery;
    private final JdbcTemplate db;
    public DocumentController(ClaimDocuments docs,FinanceConsultation finance,CooperativeDossier dossier,DeliveryDocuments delivery,JdbcTemplate db){
        this.docs=docs;this.finance=finance;this.dossier=dossier;this.delivery=delivery;this.db=db;
    }
    @PostMapping(value="/reclamations/{id}/justificatifs",consumes="multipart/form-data") @ResponseStatus(HttpStatus.CREATED)
    public ClaimDocuments.Info upload(@RequestParam(required=false) Long cooperativeId,@PathVariable long id,@RequestParam MultipartFile fichier) throws IOException {
        return docs.upload(cooperativeId,id,fichier);
    }
    @GetMapping("/reclamations/{id}/justificatifs")
    public List<ClaimDocuments.Info> list(@RequestParam(required=false) Long cooperativeId,@PathVariable long id){return docs.list(cooperativeId,id);}
    @GetMapping("/reclamations/{id}/justificatifs/{piece}")
    public ResponseEntity<byte[]> download(@RequestParam(required=false) Long cooperativeId,@PathVariable long id,@PathVariable UUID piece) throws IOException {
        var f=docs.download(cooperativeId,id,piece);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).contentType(MediaType.parseMediaType(f.info().type()))
            .header("Content-Disposition","attachment; filename=\""+piece+"."+f.info().type().split("/")[1]+"\"").body(f.bytes());
    }
    @GetMapping("/reclamations/{id}/decision")
    public Map<String,Object> decision(@RequestParam(required=false) Long cooperativeId,@PathVariable long id){
        dossier.claim(cooperativeId,id);
        return db.queryForList("select statut,motif,auteur,date_decision from reclamation_decision where reclamation_id=?",id)
            .stream().findFirst().orElseThrow(()->ApiException.notFound("Décision"));
    }
    @GetMapping("/factures/{id}/document")
    public ResponseEntity<CooperativeDossier.Bill> invoice(@RequestParam(required=false) Long cooperativeId,@PathVariable long id){
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).contentType(MediaType.APPLICATION_JSON)
            .header("Content-Disposition","attachment; filename=\"facture-"+id+".json\"").body(dossier.bill(cooperativeId,id));
    }
    @GetMapping("/factures/ventilation/{tourneeId}")
    public FinanceConsultation.Preview preview(@RequestParam(required=false) Long cooperativeId,@PathVariable long tourneeId){return finance.preview(cooperativeId,tourneeId);}
    @GetMapping("/factures/synthese")
    public FinanceConsultation.Summary summary(@RequestParam(required=false) Long cooperativeId){return finance.summary(cooperativeId);}
    @GetMapping("/commandes/{id}/documents-livraison")
    public ResponseEntity<JsonNode> delivery(@RequestParam(required=false) Long cooperativeId,@PathVariable long id){
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(delivery.proofs(cooperativeId,id));
    }
}

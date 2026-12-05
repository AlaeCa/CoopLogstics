package com.cooplogistics.ordercoop.service;

import com.cooplogistics.ordercoop.exception.ApiException;
import org.apache.commons.csv.*;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Component;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.zip.*;

@Component
public class OrderImportReader {
    public static final List<String> HEADER=List.of("commande","colis","origine","destination","designation","poidsKg","volumeM3","fragile","perissable");
    public record Row(int line,List<String> cells) {}
    public List<Row> read(String format,byte[] bytes) {
        if(bytes.length>1_048_576) throw ApiException.badRequest("Fichier supérieur à 1 Mio");
        List<Row> rows=new ArrayList<>();
        try {
            if(format.equals("csv")) {
                var decoder=StandardCharsets.UTF_8.newDecoder();
                try(var parser=CSVFormat.RFC4180.parse(new InputStreamReader(new ByteArrayInputStream(bytes),decoder))) {
                    for(var record:parser) add(rows,Math.toIntExact(record.getRecordNumber()),record.toList());
                }
            } else if(format.equals("xlsx")) {
                checkArchive(bytes);
                try(var book=new XSSFWorkbook(new ByteArrayInputStream(bytes))) {
                    if(book.getNumberOfSheets()!=1) throw ApiException.badRequest("Une feuille attendue");
                    for(var row:book.getSheetAt(0)) {
                        int line=row.getRowNum()+1;
                        if(row.getLastCellNum()!=HEADER.size()) throw invalid(line);
                        List<String> cells=new ArrayList<>();
                        for(int i=0;i<HEADER.size();i++) {
                            Cell c=row.getCell(i);
                            if(c==null) throw invalid(line);
                            cells.add(switch(c.getCellType()) {
                                case STRING -> c.getStringCellValue();
                                case NUMERIC -> java.math.BigDecimal.valueOf(c.getNumericCellValue()).stripTrailingZeros().toPlainString();
                                case BOOLEAN -> Boolean.toString(c.getBooleanCellValue());
                                default -> throw invalid(line);
                            });
                        }
                        add(rows,line,cells);
                    }
                }
            } else throw ApiException.badRequest("Format csv ou xlsx attendu");
        } catch(ApiException e){throw e;} catch(Exception e){throw ApiException.badRequest("Fichier malformé vers la ligne "+(rows.size()+1));}
        if(rows.size()<2 || !rows.get(0).cells().equals(HEADER)) throw ApiException.badRequest("En-tête ligne 1 ou fichier vide");
        return rows.subList(1,rows.size());
    }
    private void add(List<Row> rows,int line,List<String> cells){
        if(rows.size()>1000 || cells.size()!=HEADER.size() || cells.stream().anyMatch(s->s.length()>255)) throw invalid(line);
        rows.add(new Row(line,List.copyOf(cells)));
    }
    private ApiException invalid(int line){return ApiException.badRequest("Ligne "+line+" : format ou limite invalide");}
    private void checkArchive(byte[] bytes) throws IOException {
        try(var zip=new ZipInputStream(new ByteArrayInputStream(bytes))){
            int entries=0,total=0,n;
            byte[] block=new byte[8192];
            while(zip.getNextEntry()!=null){
                if(++entries>128) throw ApiException.badRequest("Archive trop complexe");
                while((n=zip.read(block))!=-1) if((total+=n)>4_194_304) throw ApiException.badRequest("Archive décompressée trop grande");
            }
        }
    }
}

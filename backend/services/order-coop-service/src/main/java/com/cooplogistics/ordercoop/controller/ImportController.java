package com.cooplogistics.ordercoop.controller;
import com.cooplogistics.ordercoop.service.OrderImportService;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.io.IOException;
import java.util.List;
@RestController
@RequestMapping("/api/imports/commandes")
public class ImportController {
    private final OrderImportService imports;
    public ImportController(OrderImportService imports){this.imports=imports;}
    @PostMapping(consumes="multipart/form-data")
    public List<OrderImportService.Result> submit(@RequestParam String format,@RequestParam MultipartFile fichier) throws IOException {
        return imports.run(format,fichier.getBytes());
    }
}

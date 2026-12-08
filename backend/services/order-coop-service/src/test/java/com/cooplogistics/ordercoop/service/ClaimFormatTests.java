package com.cooplogistics.ordercoop.service;
import java.io.ByteArrayOutputStream;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import org.apache.pdfbox.pdmodel.*;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.*;
class ClaimFormatTests {
    @Test void recognizesReadablePdfAndJpeg() throws Exception {
        var bytes=new ByteArrayOutputStream();
        try(var doc=new PDDocument()){doc.addPage(new PDPage());doc.save(bytes);}
        assertThat(ClaimDocuments.detect(bytes.toByteArray())).isEqualTo("application/pdf");
        bytes.reset();ImageIO.write(new BufferedImage(2,2,BufferedImage.TYPE_INT_RGB),"jpeg",bytes);
        assertThat(ClaimDocuments.detect(bytes.toByteArray())).isEqualTo("image/jpeg");
        assertThatThrownBy(()->ClaimDocuments.detect("%PDF-FAKE".getBytes())).isInstanceOf(com.cooplogistics.ordercoop.exception.ApiException.class);
    }
}

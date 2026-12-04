package com.cooplogistics.ordercoop;
import com.cooplogistics.ordercoop.service.OrderImportReader;
import org.junit.jupiter.api.Test;
import java.nio.file.*;
import static org.assertj.core.api.Assertions.assertThat;
class ImportTemplatesTests {
    @Test void documentedTemplatesContainTheSameTwoParcels() throws Exception {
        var reader=new OrderImportReader();
        var csv=reader.read("csv",Files.readAllBytes(Path.of("examples/commandes.csv")));
        var excel=reader.read("xlsx",Files.readAllBytes(Path.of("examples/commandes.xlsx")));
        assertThat(excel).hasSize(2).isEqualTo(csv);
    }
}

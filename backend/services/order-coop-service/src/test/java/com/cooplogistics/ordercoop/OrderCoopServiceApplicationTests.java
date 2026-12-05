package com.cooplogistics.ordercoop;

import com.cooplogistics.ordercoop.entity.*;
import com.cooplogistics.ordercoop.repository.*;
import jakarta.persistence.EntityManager;
import org.flywaydb.core.Flyway;
import org.hibernate.Hibernate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.env.Environment;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.jdbc.core.ConnectionCallback;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Testcontainers
@Transactional
class OrderCoopServiceApplicationTests {
    // No existing database, fixed host port or persistent volume is used.
    @Container
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:17.7")
            .withDatabaseName("order_coop_test")
            .withUsername("order_coop_test")
            .withPassword("ephemeral-test-only");

    @DynamicPropertySource
    static void database(DynamicPropertyRegistry properties) {
        properties.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        properties.add("spring.datasource.username", POSTGRES::getUsername);
        properties.add("spring.datasource.password", POSTGRES::getPassword);
    }

    @Autowired CooperativeRepository cooperatives;
    @Autowired AdresseRepository adresses;
    @Autowired UtilisateurRepository utilisateurs;
    @Autowired CommandeRepository commandes;
    @Autowired ColisRepository colis;
    @Autowired FactureRepository factures;
    @Autowired ReclamationRepository reclamations;
    @Autowired EntityManager em;
    @Autowired JdbcTemplate jdbc;
    @Autowired Flyway flyway;
    @Autowired Environment environment;

    @Test
    void standaloneContextDoesNotCreateANetflixDiscoveryClient(
            @Autowired org.springframework.context.ApplicationContext context) {
        assertThat(context.getBeansOfType(com.netflix.discovery.EurekaClient.class)).isEmpty();
        assertThat(environment.getProperty("spring.application.name")).isEqualTo("order-coop-service");
    }

    Cooperative a;
    Cooperative b;
    Adresse adresse;
    Commande commande;

    @BeforeEach
    void fixture() {
        a = cooperative("ICE-A");
        b = cooperative("ICE-B");
        adresse = new Adresse();
        adresse.setLibelle("Depot central");
        adresse.setVille("Rabat");
        adresses.saveAndFlush(adresse);
        commande = commande(a, "CMD-A");
    }

    private Cooperative cooperative(String ice) {
        Cooperative value = new Cooperative();
        value.setNom(ice);
        value.setIce(ice);
        value.setStatut("TEST");
        value.setVille("Rabat");
        return cooperatives.saveAndFlush(value);
    }

    private Commande commande(Cooperative cooperative, String reference) {
        Commande value = new Commande();
        value.setCooperative(cooperative);
        value.setAdresseOrigine(adresse);
        value.setAdresseDestination(adresse);
        value.setReference(reference);
        value.setStatut("TEST");
        return commandes.saveAndFlush(value);
    }

    private Utilisateur utilisateur() {
        Utilisateur value = new Utilisateur();
        value.setKeycloakId("subject-a");
        value.setNom("Utilisateur test");
        value.setEmail("test@example.invalid");
        value.setRole("TEST");
        value.setCooperative(a);
        return value;
    }

    private Colis colis() {
        Colis value = new Colis();
        value.setCommande(commande);
        value.setCodeSuivi("TRACK-A");
        value.setDesignation("Test");
        value.setPoids(new BigDecimal("1.250"));
        value.setVolume(BigDecimal.ZERO);
        return value;
    }

    private Facture facture() {
        Facture value = new Facture();
        value.setCommande(commande);
        value.setCooperative(a);
        value.setNumero("FACT-A");
        value.setDateEmission(LocalDate.of(2026, 1, 1));
        value.setMontantTotal(new BigDecimal("12.34"));
        value.setStatutPaiement("TEST");
        return value;
    }

    private Reclamation reclamation() {
        Reclamation value = new Reclamation();
        value.setCommande(commande);
        value.setType("TEST");
        value.setDescription("Description test");
        value.setStatut("TEST");
        return value;
    }

    @Test
    void flywayMigratesV1AndHibernateValidatesPostgres() {
        assertThat(jdbc.queryForObject("select version()", String.class)).startsWith("PostgreSQL 17.");
        flyway.validate();
        assertThat(flyway.info().current().getVersion().toString()).isEqualTo("2");
        assertThat(flyway.info().applied()[0].getVersion().toString()).isEqualTo("1");
        assertThat(flyway.info().pending()).isEmpty();
        assertThat(jdbc.queryForObject("select count(*) from flyway_schema_history where success", Integer.class)).isEqualTo(2);
        assertThat(environment.getProperty("spring.jpa.hibernate.ddl-auto")).isEqualTo("validate");
        assertThat(environment.getProperty("spring.jpa.open-in-view", Boolean.class)).isFalse();
        assertThat(environment.getProperty("spring.cloud.config.enabled", Boolean.class)).isFalse();
        assertThat(environment.getProperty("server.port", Integer.class)).isEqualTo(8084);
    }

    @Test
    void cooperativeAndAdresseQueriesSupportPagination() {
        assertThat(cooperatives.findByIce("ICE-A")).contains(a);
        assertThat(cooperatives.existsByIce("ICE-A")).isTrue();
        var page = cooperatives.findByVille("Rabat", PageRequest.of(0, 1, Sort.by("id")));
        assertThat(page.getTotalElements()).isEqualTo(2);
        assertThat(page.getContent()).containsExactly(a);
        assertThat(cooperatives.findByStatut("TEST", PageRequest.of(0, 10)).getTotalElements()).isEqualTo(2);
        assertThat(adresses.findByVille("Rabat", PageRequest.of(0, 10)).getContent()).containsExactly(adresse);
        assertThat(adresses.findByLibelleContainingIgnoreCase("CENTRAL", PageRequest.of(0, 10)).getContent()).containsExactly(adresse);
    }

    @Test
    void utilisateurQueriesKeepCooperativesSeparateAndAllowNoCooperative() {
        Utilisateur user = utilisateurs.saveAndFlush(utilisateur());
        assertThat(user.getDateCreation()).isNotNull();
        assertThat(user.getActif()).isTrue();
        assertThat(utilisateurs.findByKeycloakId("subject-a")).contains(user);
        assertThat(utilisateurs.existsByKeycloakId("subject-a")).isTrue();
        assertThat(utilisateurs.findByEmail(user.getEmail())).containsExactly(user);
        assertThat(utilisateurs.findByIdAndCooperative_Id(user.getId(), b.getId())).isEmpty();
        assertThat(utilisateurs.findByCooperative_Id(a.getId(), PageRequest.of(0, 10)).getContent()).containsExactly(user);
        assertThat(utilisateurs.findByCooperative_IdAndActifTrue(b.getId(), PageRequest.of(0, 10))).isEmpty();
        user.setCooperative(null);
        user.setActif(false);
        utilisateurs.saveAndFlush(user);
        assertThat(utilisateurs.findByCooperative_IdAndActifTrue(a.getId(), PageRequest.of(0, 10))).isEmpty();
    }

    @Test
    void commandesAreScopedAndPaginated() {
        commande(b, "CMD-B");
        assertThat(commandes.findByIdAndCooperative_Id(commande.getId(), a.getId())).contains(commande);
        assertThat(commandes.findByIdAndCooperative_Id(commande.getId(), b.getId())).isEmpty();
        assertThat(commandes.findByReferenceAndCooperative_Id("CMD-A", b.getId())).isEmpty();
        assertThat(commandes.existsByReference("CMD-A")).isTrue();
        assertThat(commandes.findByCooperative_Id(a.getId(), PageRequest.of(0, 10)).getContent()).containsExactly(commande);
        assertThat(commandes.findByCooperative_IdAndStatut(a.getId(), "TEST", PageRequest.of(0, 10)).getContent()).containsExactly(commande);
        assertThat(commande.getPoidsTotal()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(commande.getVolumeTotal()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(commande.getDateCreation()).isNotNull();
    }

    @Test
    void colisAreScopedThroughTheirCommandeAndDefaultsPersist() {
        Colis value = colis.saveAndFlush(colis());
        em.clear();
        Colis reloaded = colis.findByIdAndCommande_Cooperative_Id(value.getId(), a.getId()).orElseThrow();
        assertThat(reloaded.getFragile()).isFalse();
        assertThat(reloaded.getPerissable()).isFalse();
        assertThat(reloaded.getPoids()).isEqualByComparingTo("1.250");
        assertThat(colis.findByIdAndCommande_Cooperative_Id(value.getId(), b.getId())).isEmpty();
        assertThat(colis.findByCodeSuiviAndCommande_Cooperative_Id("TRACK-A", b.getId())).isEmpty();
        assertThat(colis.existsByCodeSuivi("TRACK-A")).isTrue();
        assertThat(colis.findByCommande_IdAndCommande_Cooperative_Id(commande.getId(), a.getId(), PageRequest.of(0, 10)).getTotalElements()).isEqualTo(1);
        assertThat(colis.findByCommande_IdAndCommande_Cooperative_Id(commande.getId(), b.getId(), PageRequest.of(0, 10))).isEmpty();
    }

    @Test
    void facturesAreScopedByTheirCooperative() {
        Facture value = factures.saveAndFlush(facture());
        assertThat(factures.findByIdAndCooperative_Id(value.getId(), a.getId())).contains(value);
        assertThat(factures.findByIdAndCooperative_Id(value.getId(), b.getId())).isEmpty();
        assertThat(factures.findByNumeroAndCooperative_Id("FACT-A", b.getId())).isEmpty();
        assertThat(factures.findByCommande_IdAndCooperative_Id(commande.getId(), a.getId())).contains(value);
        assertThat(factures.findByCommande_IdAndCooperative_Id(commande.getId(), b.getId())).isEmpty();
        assertThat(factures.findByCooperative_Id(a.getId(), PageRequest.of(0, 10)).getContent()).containsExactly(value);
        assertThat(factures.existsByNumero("FACT-A")).isTrue();
        assertThat(factures.existsByCommande_Id(commande.getId())).isTrue();
    }

    @Test
    void reclamationsAreScopedThroughTheirCommande() {
        Reclamation value = reclamations.saveAndFlush(reclamation());
        assertThat(value.getDateCreation()).isNotNull();
        assertThat(reclamations.findByIdAndCommande_Cooperative_Id(value.getId(), a.getId())).contains(value);
        assertThat(reclamations.findByIdAndCommande_Cooperative_Id(value.getId(), b.getId())).isEmpty();
        assertThat(reclamations.findByCommande_Cooperative_Id(a.getId(), PageRequest.of(0, 10)).getContent()).containsExactly(value);
        assertThat(reclamations.findByCommande_IdAndCommande_Cooperative_Id(commande.getId(), b.getId(), PageRequest.of(0, 10))).isEmpty();
        assertThat(reclamations.findByCommande_Cooperative_IdAndStatut(a.getId(), "TEST", PageRequest.of(0, 10)).getContent()).containsExactly(value);
    }

    @Test
    void explicitCreationDatesArePreservedAndRelationsStayLazy() {
        LocalDateTime supplied = LocalDateTime.of(2025, 1, 2, 12, 30);
        Utilisateur user = utilisateur();
        user.setDateCreation(supplied);
        utilisateurs.saveAndFlush(user);
        Colis parcel = colis.saveAndFlush(colis());
        Facture invoice = factures.saveAndFlush(facture());
        Reclamation claim = reclamation();
        claim.setDateCreation(supplied);
        reclamations.saveAndFlush(claim);
        em.clear();
        assertThat(utilisateurs.findById(user.getId()).orElseThrow().getDateCreation()).isEqualTo(supplied);
        assertThat(Hibernate.isInitialized(utilisateurs.findById(user.getId()).orElseThrow().getCooperative())).isFalse();
        assertThat(Hibernate.isInitialized(colis.findById(parcel.getId()).orElseThrow().getCommande())).isFalse();
        assertThat(Hibernate.isInitialized(factures.findById(invoice.getId()).orElseThrow().getCommande())).isFalse();
        Reclamation loadedClaim = reclamations.findById(claim.getId()).orElseThrow();
        assertThat(loadedClaim.getDateCreation()).isEqualTo(supplied);
        assertThat(Hibernate.isInitialized(loadedClaim.getCommande())).isFalse();
        Commande loaded = commandes.findById(commande.getId()).orElseThrow();
        assertThat(Hibernate.isInitialized(loaded.getCooperative())).isFalse();
        assertThat(Hibernate.isInitialized(loaded.getAdresseOrigine())).isFalse();
        assertThat(Hibernate.isInitialized(loaded.getAdresseDestination())).isFalse();
    }

    @Test
    void jpaRejectsRequiredFieldsAndExplicitNullDefaults() {
        Colis invalid = colis();
        invalid.setFragile(null);
        assertThatThrownBy(() -> colis.saveAndFlush(invalid))
                .isInstanceOf(org.springframework.dao.DataIntegrityViolationException.class);
    }

    @ParameterizedTest(name = "{0}: SQLSTATE {1}")
    @CsvSource({
        "cooperative_nom,23502", "cooperative_ice,23505", "utilisateur_keycloak,23505",
        "utilisateur_cooperative_fk,23503", "adresse_ville,23502", "latitude,23514", "longitude,23514",
        "commande_reference,23505", "commande_cooperative_fk,23503", "commande_adresse_fk,23503",
        "commande_poids,23514", "commande_volume,23514", "colis_code,23505", "colis_poids,23514",
        "colis_volume,23514", "colis_commande_fk,23503", "facture_commande,23505", "facture_numero,23505",
        "facture_montant,23514", "reclamation_description,23502", "reclamation_commande_fk,23503"
    })
    void postgresEnforcesV1Constraints(String scenario, String expectedState) {
        utilisateurs.saveAndFlush(utilisateur());
        colis.saveAndFlush(colis());
        factures.saveAndFlush(facture());
        reclamations.saveAndFlush(reclamation());
        String sql = switch (scenario) {
            case "cooperative_nom" -> "update cooperative set nom=null";
            case "cooperative_ice" -> "update cooperative set ice='ICE-A' where ice='ICE-B'";
            case "utilisateur_keycloak" -> "insert into utilisateur(keycloak_id,nom,email,role) values ('subject-a','N','e','R')";
            case "utilisateur_cooperative_fk" -> "update utilisateur set cooperative_id=-1";
            case "adresse_ville" -> "update adresse set ville=null";
            case "latitude" -> "update adresse set latitude=91";
            case "longitude" -> "update adresse set longitude=-181";
            case "commande_reference" -> "insert into commande(cooperative_id,adresse_origine_id,adresse_destination_id,reference,statut) select cooperative_id,adresse_origine_id,adresse_destination_id,reference,statut from commande";
            case "commande_cooperative_fk" -> "update commande set cooperative_id=-1";
            case "commande_adresse_fk" -> "update commande set adresse_destination_id=-1";
            case "commande_poids" -> "update commande set poids_total=-1";
            case "commande_volume" -> "update commande set volume_total=-1";
            case "colis_code" -> "insert into colis(commande_id,code_suivi,designation,poids,volume) select commande_id,code_suivi,designation,poids,volume from colis";
            case "colis_poids" -> "update colis set poids=0";
            case "colis_volume" -> "update colis set volume=-1";
            case "colis_commande_fk" -> "update colis set commande_id=-1";
            case "facture_commande" -> "insert into facture(cooperative_id,commande_id,numero,date_emission,montant_total,statut_paiement) select cooperative_id,commande_id,'OTHER',date_emission,montant_total,statut_paiement from facture";
            case "facture_numero" -> {
                Commande second = commande(a, "CMD-SECOND");
                yield "insert into facture(cooperative_id,commande_id,numero,date_emission,montant_total,statut_paiement) select cooperative_id," + second.getId() + ",numero,date_emission,montant_total,statut_paiement from facture";
            }
            case "facture_montant" -> "update facture set montant_total=-1";
            case "reclamation_description" -> "update reclamation set description=null";
            case "reclamation_commande_fk" -> "update reclamation set commande_id=-1";
            default -> throw new IllegalArgumentException(scenario);
        };
        // JDBC bypasses JPA so these assertions test the actual V1 constraints.
        jdbc.execute((ConnectionCallback<Void>) connection -> {
            var savepoint = connection.setSavepoint();
            try (var statement = connection.createStatement()) {
                assertThatThrownBy(() -> statement.executeUpdate(sql))
                        .isInstanceOf(SQLException.class)
                        .satisfies(error -> assertThat(((SQLException) error).getSQLState()).isEqualTo(expectedState));
            } finally {
                connection.rollback(savepoint);
                connection.releaseSavepoint(savepoint);
            }
            return null;
        });
    }
}

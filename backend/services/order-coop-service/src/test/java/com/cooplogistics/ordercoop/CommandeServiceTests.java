package com.cooplogistics.ordercoop;
import com.cooplogistics.ordercoop.config.CooperativeAccessPolicy;
import com.cooplogistics.ordercoop.dto.*;
import com.cooplogistics.ordercoop.entity.*;
import com.cooplogistics.ordercoop.exception.ApiException;
import com.cooplogistics.ordercoop.mapper.OrderCoopMapper;
import com.cooplogistics.ordercoop.repository.*;
import com.cooplogistics.ordercoop.service.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpStatus;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class CommandeServiceTests {
    CommandeRepository commandes;
    CooperativeRepository cooperatives;
    AdresseRepository adresses;
    ColisRepository colis;
    CooperativeAccessPolicy access;
    ReferenceGenerator references;
    CommandeService service;
    @BeforeEach void setup() {
        commandes=mock(CommandeRepository.class); cooperatives=mock(CooperativeRepository.class);
        adresses=mock(AdresseRepository.class); colis=mock(ColisRepository.class);
        access=mock(CooperativeAccessPolicy.class); references=mock(ReferenceGenerator.class);
        service=new CommandeService(commandes,cooperatives,adresses,colis,new OrderCoopMapper(),access,references,new CommandeStatusPolicy());
    }
    ColisRequest parcel(String weight, String volume) {
        return new ColisRequest("DEMO",new BigDecimal(weight),new BigDecimal(volume),false,false,null);
    }
    CommandeRequest request(List<ColisRequest> parcels) { return new CommandeRequest(1L,2L,3L,null,parcels); }
    void existingParents() {
        Cooperative cooperative=new Cooperative(); cooperative.setId(1L);
        when(cooperatives.findById(1L)).thenReturn(Optional.of(cooperative));
        Adresse from=new Adresse(); from.setId(2L); Adresse to=new Adresse(); to.setId(3L);
        when(adresses.findById(2L)).thenReturn(Optional.of(from)); when(adresses.findById(3L)).thenReturn(Optional.of(to));
    }
    @Test void computesExactTotalsAndNeverUsesClientReferences() {
        existingParents(); when(references.commande()).thenReturn("CMD-unit");
        when(references.colis()).thenReturn("COL-1","COL-2");
        when(commandes.saveAndFlush(any())).thenAnswer(invocation -> { Commande c=invocation.getArgument(0); c.setId(4L); return c; });
        CommandeResponse result=service.create(request(List.of(parcel("0.100","1.111"),parcel("0.200","2.222"))));
        assertThat(result.poidsTotal()).isEqualByComparingTo("0.300");
        assertThat(result.volumeTotal()).isEqualByComparingTo("3.333");
        assertThat(result.reference()).isEqualTo("CMD-unit");
        assertThat(result.statut()).isEqualTo("EN_ATTENTE");
        assertThat(result.colis()).extracting(ColisResponse::codeSuivi).containsExactly("COL-1","COL-2");
        verify(access).requireCooperative(1L);
        verify(colis).saveAllAndFlush(anyList());
    }
    @Test void rejectsAggregateNumericOverflowBeforeAnyWrite() {
        existingParents();
        assertThatThrownBy(() -> service.create(request(List.of(parcel("999999999.999","0"),parcel("0.001","0")))))
                .isInstanceOf(ApiException.class).satisfies(e -> assertThat(((ApiException)e).status()).isEqualTo(HttpStatus.BAD_REQUEST));
        verify(commandes,never()).saveAndFlush(any()); verifyNoInteractions(colis,references);
    }
    @Test void missingCooperativeDoesNotWrite() {
        when(cooperatives.findById(1L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.create(request(List.of(parcel("1","0")))))
                .isInstanceOf(ApiException.class).satisfies(e -> assertThat(((ApiException)e).status()).isEqualTo(HttpStatus.NOT_FOUND));
        verifyNoInteractions(commandes,colis,adresses,references);
    }
    @Test void authorizationIsCheckedBeforeReadingData() {
        doThrow(new ApiException(HttpStatus.FORBIDDEN,"Denied")).when(access).requireCooperative(1L);
        assertThatThrownBy(() -> service.create(request(List.of(parcel("1","0"))))).isInstanceOf(ApiException.class);
        verifyNoInteractions(commandes,cooperatives,adresses,colis,references);
    }
    @Test void forbiddenTransitionDoesNotSave() {
        Commande c=new Commande(); c.setStatut("LIVREE");
        when(commandes.findForStatusUpdate(2L,1L)).thenReturn(Optional.of(c));
        assertThatThrownBy(() -> service.changeStatus(2L,1L,new StatutRequest(CommandeStatut.EN_COURS)))
                .isInstanceOf(ApiException.class);
        verify(commandes,never()).saveAndFlush(any());
    }
    @ParameterizedTest @CsvSource({
        "EN_ATTENTE,EN_COURS,true", "EN_ATTENTE,ANNULEE,true", "EN_COURS,LIVREE,true", "EN_COURS,ECHEC,true",
        "EN_ATTENTE,LIVREE,false", "EN_ATTENTE,ECHEC,false", "EN_COURS,ANNULEE,false",
        "LIVREE,EN_COURS,false", "ECHEC,EN_ATTENTE,false", "ANNULEE,EN_ATTENTE,false", "UNKNOWN,EN_COURS,false",
        "LIVREE,LIVREE,true", "EN_ATTENTE,EN_ATTENTE,true"})
    void proposedStateMachine(String current, CommandeStatut target, boolean allowed) {
        CommandeStatusPolicy policy=new CommandeStatusPolicy();
        if (allowed) assertThatCode(() -> policy.verify(current,target)).doesNotThrowAnyException();
        else assertThatThrownBy(() -> policy.verify(current,target)).isInstanceOf(ApiException.class);
    }
    @Test void defaultPolicyNeverTreatsRequestedCooperativeIdAsAuthorization() {
        CooperativeAccessPolicy policy=new CooperativeAccessPolicy(false,"127.0.0.1");
        assertThatThrownBy(() -> policy.requireCooperative(1L)).isInstanceOf(ApiException.class);
        assertThatThrownBy(policy::requireAdministration).isInstanceOf(ApiException.class);
        assertThatThrownBy(() -> new CooperativeAccessPolicy(true,"0.0.0.0")).isInstanceOf(IllegalStateException.class);
    }
}

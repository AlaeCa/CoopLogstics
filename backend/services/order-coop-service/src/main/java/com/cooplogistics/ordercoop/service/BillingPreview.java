package com.cooplogistics.ordercoop.service;

import java.math.*;
import java.util.*;
import com.cooplogistics.ordercoop.exception.ApiException;

/** Splits a finalized share within one cooperative. Has no invoice write operation. */
public final class BillingPreview {
    private BillingPreview(){}
    public record Line(long commandeId,BigDecimal montant){}
    private record Division(long id,BigInteger base,BigInteger remainder){}
    public static List<Line> split(BigDecimal amount,Map<Long,BigDecimal> kg){
        BigInteger cents=amount.movePointRight(2).toBigIntegerExact();
        if(cents.signum()<0 || kg.isEmpty() || kg.values().stream().anyMatch(w->w.signum()<=0))throw ApiException.conflict("Poids ou montant indisponible");
        BigInteger total=kg.values().stream().map(BillingPreview::grams).reduce(BigInteger.ZERO,BigInteger::add);
        List<Division> divisions=new ArrayList<>();
        kg.forEach((id,weight)->{
            var qr=cents.multiply(grams(weight)).divideAndRemainder(total);
            divisions.add(new Division(id,qr[0],qr[1]));
        });
        divisions.sort(Comparator.comparing(Division::remainder).reversed().thenComparingLong(Division::id));
        int extra=cents.subtract(divisions.stream().map(Division::base).reduce(BigInteger.ZERO,BigInteger::add)).intValueExact();
        List<Line> result=new ArrayList<>();
        for(var d:divisions)result.add(new Line(d.id,new BigDecimal(d.base.add(extra-->0?BigInteger.ONE:BigInteger.ZERO),2)));
        return result;
    }
    private static BigInteger grams(BigDecimal kg){return kg.movePointRight(3).toBigIntegerExact();}
}

package com.cooplogistics.ordercoop.service;
import java.math.BigDecimal;
public interface Geocoder {
    record Coordinates(BigDecimal latitude, BigDecimal longitude){}
    Coordinates search(String address);
}

package com.marketmaker.domain;

public record Execution(
    String id,
    long time,
    String makerOrderId,
    String takerOrderId,
    String makerOwner,
    String takerOwner,
    Side takerSide,
    long price,
    long quantity) {}

package com.marketmaker.simulation;

public record OrderView(String id, String side, long price, long quantity, String status) {}

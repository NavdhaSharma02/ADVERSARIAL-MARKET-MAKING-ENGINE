package com.marketmaker.simulation;

public record AuditEvent(long sequence, long time, String type, String message) {}

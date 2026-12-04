package com.marketmaker.strategy;

/** The actual strategy intention and the rule that determined each side. */
public record QuoteDecision(QuoteIntent intent, String bidReason, String askReason) {
  public static QuoteDecision unavailable(String reason) {
    return new QuoteDecision(QuoteIntent.EMPTY, reason, reason);
  }
}

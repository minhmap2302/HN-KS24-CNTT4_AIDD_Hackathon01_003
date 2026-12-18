package com.deskhub.dto;

import com.fasterxml.jackson.databind.JsonNode;

public class CheckoutRequest {
  private JsonNode cardReturned;

  public Boolean getCardReturned() {
    if (cardReturned == null || !cardReturned.isBoolean()) {
      return null;
    }
    return cardReturned.booleanValue();
  }

  public void setCardReturned(JsonNode cardReturned) {
    this.cardReturned = cardReturned;
  }
}

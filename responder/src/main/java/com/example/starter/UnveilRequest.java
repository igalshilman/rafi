package com.example.starter;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

public final class UnveilRequest {
  private final String clientPublicKeyBase64;
  private final List<String> itemsToUnveil;

  @JsonCreator
  public UnveilRequest(@JsonProperty("client") String clientPublicKeyBase64, @JsonProperty("items") List<String> itemsToUnveil) {
    this.clientPublicKeyBase64 = clientPublicKeyBase64;
    this.itemsToUnveil = itemsToUnveil;
  }

  public String getClientPublicKeyBase64() {
    return clientPublicKeyBase64;
  }

  public List<String> getItemsToUnveil() {
    return itemsToUnveil;
  }
}

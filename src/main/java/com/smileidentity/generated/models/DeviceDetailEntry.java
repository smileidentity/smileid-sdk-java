package com.smileidentity.generated.models;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;

/**
 * One device detail: {@code {name, value}}. Smile ID reads only the entry named {@code ip}, one
 * IPv4 or IPv6 address of the end user's device.
 */
@JsonPropertyOrder({"name", "value"})
public final class DeviceDetailEntry {

  @JsonProperty("name")
  private final String name;

  @JsonProperty("value")
  private final String value;

  public DeviceDetailEntry(String name, String value) {
    this.name = name;
    this.value = value;
  }

  public String getName() {
    return name;
  }

  public String getValue() {
    return value;
  }
}

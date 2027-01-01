package com.sigl.notifications.domain;

/** Channels a user wants for one category; both may be off. */
public record ChannelChoice(boolean inPlatform, boolean email) {

  /** Applied until the user chooses otherwise. */
  public static final ChannelChoice DEFAULT = new ChannelChoice(true, true);

  public static final ChannelChoice PLATFORM_ONLY = new ChannelChoice(true, false);
}

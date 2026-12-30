/*
 * AsyncGroupError.java
 * Copyright (C) 2026 Takayuki Sato. All Rights Reserved.
 */
package com.github.sttk.sabi;

/** Represents error reasons that can occur while running tasks in an {@link AsyncGroup}. */
public sealed interface AsyncGroupError {

  /** Indicates that waiting for an asynchronous task to complete was interrupted. */
  record TaskInterrupted() implements AsyncGroupError {}

  /** Indicates that an {@link Throwable} was thrown. */
  record ThrowableOccurred() implements AsyncGroupError {}
}

/*
 * LogicError.java
 * Copyright (C) 2026 Takayuki Sato. All Rights Reserved.
 */
package com.github.sttk.sabi;

import java.util.List;

/**
 * Represents error reasons recorded when an unhandled {@link Throwable} occurs during logic
 * runnings.
 */
public sealed interface LogicError {
  /** Indicates that a {@link Throwable} occurred during transaction execution. */
  record ThrowableOccurred() implements LogicError {}

  /**
   * Indicates that one or more logic executions failed within a {@link LogicRun} or {@link
   * LogicTxn}.
   *
   * @param errors the list of error entries produced by the failed logic executions
   */
  record FailToRunLogic(List<ErrEntry> errors) implements LogicError {}
}

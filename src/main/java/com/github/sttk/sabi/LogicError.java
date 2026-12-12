/*
 * LogicTxnError.java
 * Copyright (C) 2026 Takayuki Sato. All Rights Reserved.
 */
package com.github.sttk.sabi;

import java.util.List;

/**
 * Represents error reasons recorded when an unhandled {@link RuntimeException} or {@link Error}
 * occurs during logic runnings.
 */
public sealed interface LogicError {

  /** Indicates that an unhandled {@link RuntimeException} occurred during transaction execution. */
  record RuntimeExceptionOccurred() implements LogicError {}

  /**
   * Indicates that an {@link Error} or other {@link Throwable} occurred during transaction
   * execution.
   */
  record ErrorOccurred() implements LogicError {}

  /**
   * Indicates that one or more logic executions failed within a {@link LogicRun} or {@link
   * LogicTxn}.
   *
   * @param errors the list of error entries produced by the failed logic executions
   */
  record FailToRunLogic(List<ErrEntry> errors) implements LogicError {}
}

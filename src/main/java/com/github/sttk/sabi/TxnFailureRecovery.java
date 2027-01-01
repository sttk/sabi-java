/*
 * TxnFailureRecovery.java
 * Copyright (C) 2026-2027 Takayuki Sato. All Rights Reserved.
 */
package com.github.sttk.sabi;

/** Defines recommended recovery actions to handle transaction failures. */
public enum TxnFailureRecovery {

  /** Indicates that no recovery action is required. */
  NoActionRequired,

  /**
   * Indicates that the logic should be rerun and committed again without further changes.
   *
   * <p>Other connections may already have been committed, so the logic to be rerun must be
   * idempotent.
   */
  RerunLogicAndCommit,

  /**
   * Indicates that the root cause must be resolved before rerunning logic and committing.
   *
   * <p>Other connections may already have been committed, so the logic to be rerun must be
   * idempotent.
   */
  ResolveCauseThenRerunLogicAndCommit,

  /** Indicates that the root cause must be resolved before rerunning the post-commit phase. */
  ResolveCauseThenRerunPostCommit,

  /** Indicates that both the root cause and any resulting data inconsistency must be resolved. */
  ResolveCauseAndInconsistency,

  /** Indicates an impossible state occurred that requires investigation. */
  InvestigateBecauseImpossible,

  /** Indicates that manual intervention is required to roll back changes. */
  ManualRollbackRequired,
}

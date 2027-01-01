/*
 * DataHubError.java
 * Copyright (C) 2026-2027 Takayuki Sato. All Rights Reserved.
 */
package com.github.sttk.sabi;

import java.util.List;

/**
 * Represents error reasons produced by {@link DataHub}, {@link Globals}, {@link LogicRunner},
 * {@link LogicRun}, and {@link LogicTxn} operations.
 */
public sealed interface DataHubError {

  /**
   * Indicates that setting up one or more global data sources failed.
   *
   * @param errors the list of error entries collected during global data source setup
   */
  record FailToSetupGlobalDataSrcs(List<ErrEntry> errors) implements DataHubError {}

  /**
   * Indicates that setting up one or more local data sources failed.
   *
   * @param errors the list of error entries collected during local data source setup
   */
  record FailToSetupLocalDataSrcs(List<ErrEntry> errors) implements DataHubError {}

  /**
   * Indicates that no data source was found for the requested data connection name.
   *
   * @param name the logical name of the requested data source
   * @param typeName the expected class name of the data connection
   */
  record NoDataSrcToCreateDataConn(String name, String typeName) implements DataHubError {}

  /**
   * Indicates that using the GetDataConn method is prohibited outside LogicRunner#Run/Txn,
   * LogicRun#Run/RunForce/RunOrBlock, LogicTxn#Run/RunForce/RunOrBlock.
   *
   * @param name the registered name of the requested data connection.
   */
  record GettingDataConnIsNotAllowedOutsideLogicExecution(String name) implements DataHubError {}

  /**
   * Indicates that a new logic execution was requested before the previous one finished (e.g., End
   * or EndTxn has not been called).
   */
  record LogicExecutionAlreadyInProgress() implements DataHubError {}

  /**
   * Indicates that the {@link DataHub} is in an abnormal state after an unhandled {@link
   * RuntimeException} or {@link Error} caused an abnormal termination.
   */
  record AbnormalState() implements DataHubError {}

  /**
   * Indicates that a logic execution was started on a {@link DataHub} that was created while global
   * data sources were registered with {@link Globals#uses} but had not been set up.
   *
   * <p>{@link Globals#setup} or {@link Globals#setupWithOrder} must be called before the first
   * {@link DataHub} is created. Creating a {@link DataHub} fixes the global data sources, so
   * calling either method afterwards does nothing.
   *
   * <p>Applications that register no global data sources do not need to call either method.
   */
  record GlobalSetupNotCalled() implements DataHubError {}

  /**
   * Indicates that the global data sources were already fixed by an earlier {@link Globals#setup}
   * or {@link Globals#setupWithOrder} call, or by creating a {@link DataHub}.
   */
  record AlreadySetupGlobalDataSrcs() implements DataHubError {}
}

/*
 * Logic.java
 * Copyright (C) 2022-2027 Takayuki Sato. All Rights Reserved.
 */
package com.github.sttk.sabi;

import com.github.sttk.errs.Err;

/**
 * Functional interface representing a unit of business logic executed with a data access interface.
 *
 * <p>Instances of this interface are passed to {@link DataAcc#run(Logic)}, {@link
 * LogicRunner#run(Logic)}, {@link LogicRunner#txn(Logic)}, {@link LogicRun}, or {@link LogicTxn}.
 *
 * <p>Because of type erasure, the type argument {@code D} cannot be checked before execution. If
 * the {@link DataHub} does not implement {@code D}, a {@link ClassCastException} is thrown when the
 * logic is invoked, and it is handled like any other unchecked exception thrown by the logic. It is
 * not converted into an {@link Err}. Unless an enclosing logic catches it during a {@link
 * LogicRunner}, {@link LogicRun}, or {@link LogicTxn} execution, the {@link DataHub} is terminated
 * abnormally and can no longer be used. In a transaction, uncommitted connections are rolled back
 * first.
 *
 * @param <D> the type of data access interface passed to the logic execution method
 */
@FunctionalInterface
public interface Logic<D> {

  /**
   * Executes the business logic using the provided data access instance.
   *
   * @param data the data access instance (typically a {@link DataHub} implementing a custom data
   *     access interface)
   * @throws Err if an error occurs during logic execution
   */
  void run(D data) throws Err;
}

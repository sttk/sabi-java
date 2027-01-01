/*
 * LogicTxn.java
 * Copyright (C) 2026-2027 Takayuki Sato. All Rights Reserved.
 */
package com.github.sttk.sabi;

import com.github.sttk.errs.Err;
import java.util.ArrayList;

/**
 * Executes a sequence of {@link Logic} units within a single transaction scope.
 *
 * <p>A {@code LogicTxn} is started via {@link LogicRunner#beginTxn()} and completed by calling
 * {@link #endTxn()}. If all executed logic units succeed without {@link Err}, connections are
 * committed; otherwise, uncommitted connections are rolled back and failure reports are dispatched.
 */
public final class LogicTxn {

  private final DataHub hub;
  private final ArrayList<ErrEntry> errors;
  private LogicErrAt errAt;
  private int index;

  LogicTxn(DataHub hub) {
    this.hub = hub;
    this.index = 0;
    this.errors = new ArrayList<>();

    try {
      this.hub.dataRun.begin();
      this.errAt = LogicErrAt.Run;
    } catch (Err err) {
      this.errors.add(new ErrEntry(0, "", err));
      this.errAt = LogicErrAt.Begin;
    } catch (Throwable t) {
      this.hub.dataRun.abend();
      throw Fatal.throwable(t);
    }
  }

  /**
   * Executes the specified {@link Logic} if no prior {@link Err} has occurred and execution has not
   * been blocked or terminated abnormally.
   *
   * <p>If {@code logic} throws an {@link Err}, it is recorded and the transaction will be rolled
   * back when {@link #endTxn()} is called. If an unhandled {@link RuntimeException} or {@link
   * Error} is thrown, uncommitted connections are rolled back, the {@link DataHub} is terminated
   * abnormally, and the exception or error is rethrown.
   *
   * @param <D> the type of data access interface expected by the logic
   * @param logic the logic unit to execute
   * @return this {@code LogicTxn} instance for method chaining
   */
  @SuppressWarnings("unchecked")
  public <D> LogicTxn run(Logic<D> logic) {
    int index = this.index;
    this.index++;

    if (this.hub.dataRun.isAbnormal()) {
      return this;
    }

    switch (this.errAt) {
      case Run:
        if (this.errors.isEmpty()) {
          try {
            logic.run((D) this.hub);
          } catch (Err err) {
            var name = String.format("LogicTxn#run(logic-%d)", index);
            this.errors.add(new ErrEntry(index, name, err));
          } catch (Throwable t) {
            var name = String.format("LogicTxn#run(logic-%d)", index);
            var err = new Err(new LogicError.ThrowableOccurred(), t);
            this.errors.add(new ErrEntry(index, name, err));
            rollbackAndAbendInFatal(t);
            throw Fatal.throwable(t);
          }
        }
        return this;
      default:
        return this;
    }
  }

  /**
   * Executes the specified {@link Logic} even if a prior {@link #run(Logic)} or {@link
   * #runForce(Logic)} call recorded an {@link Err}, provided execution has not been blocked by
   * {@link #runOrBlock(Logic)}, setup did not fail, and the {@link DataHub} is not in an abnormal
   * state.
   *
   * @param <D> the type of data access interface expected by the logic
   * @param logic the logic unit to execute
   * @return this {@code LogicTxn} instance for method chaining
   */
  @SuppressWarnings("unchecked")
  public <D> LogicTxn runForce(Logic<D> logic) {
    int index = this.index;
    this.index++;

    if (this.hub.dataRun.isAbnormal()) {
      return this;
    }

    switch (this.errAt) {
      case Run:
        try {
          logic.run((D) this.hub);
        } catch (Err err) {
          var name = String.format("LogicTxn#runForce(logic-%d)", index);
          this.errors.add(new ErrEntry(index, name, err));
        } catch (Throwable t) {
          var name = String.format("LogicTxn#runForce(logic-%d)", index);
          var err = new Err(new LogicError.ThrowableOccurred(), t);
          this.errors.add(new ErrEntry(index, name, err));
          rollbackAndAbendInFatal(t);
          throw Fatal.throwable(t);
        }
        return this;
      default:
        return this;
    }
  }

  /**
   * Executes the specified {@link Logic} if no prior {@link Err} has occurred, and blocks all
   * subsequent {@link #run(Logic)}, {@link #runForce(Logic)}, and {@link #runOrBlock(Logic)} calls
   * in this transaction if it throws an {@link Err}.
   *
   * @param <D> the type of data access interface expected by the logic
   * @param logic the logic unit to execute
   * @return this {@code LogicTxn} instance for method chaining
   */
  @SuppressWarnings("unchecked")
  public <D> LogicTxn runOrBlock(Logic<D> logic) {
    int index = this.index;
    this.index++;

    if (this.hub.dataRun.isAbnormal()) {
      return this;
    }

    switch (this.errAt) {
      case Run:
        if (this.errors.isEmpty()) {
          try {
            logic.run((D) this.hub);
          } catch (Err err) {
            var name = String.format("LogicTxn#runOrBlock(logic-%d)", index);
            this.errors.add(new ErrEntry(index, name, err));
            this.errAt = LogicErrAt.Block;
          } catch (Throwable t) {
            var name = String.format("LogicTxn#runOrBlock(logic-%d)", index);
            var err = new Err(new LogicError.ThrowableOccurred(), t);
            this.errors.add(new ErrEntry(index, name, err));
            this.errAt = LogicErrAt.Block;
            rollbackAndAbendInFatal(t);
            throw Fatal.throwable(t);
          }
        }
        return this;
      default:
        return this;
    }
  }

  /**
   * Completes this transaction by committing all connections if no errors occurred, or rolling back
   * uncommitted connections and closing resources otherwise.
   *
   * @throws Err if the {@link DataHub} is in an abnormal state, local data source setup failed, one
   *     or more logic executions failed, or committing the transaction failed
   */
  public void endTxn() throws Err {
    if (this.hub.dataRun.isAbnormal()) {
      throw new Err(new DataHubError.AbnormalState());
    }

    switch (this.errAt) {
      case Begin:
        throw this.errors.get(0).err();

      case Run:
        {
          Err txnErr = null;
          Throwable firstThrowable = null;
          if (!this.errors.isEmpty()) {
            txnErr = new Err(new LogicError.FailToRunLogic(this.errors));
          }
          var builders = this.hub.dataRun.newTxnFailureReportBuilders(txnErr);
          if (txnErr == null) {
            try {
              this.hub.dataRun.commit(builders);
            } catch (Err err) {
              txnErr = err;
            } catch (Throwable t) {
              txnErr = new Err(new LogicError.ThrowableOccurred(), t);
              firstThrowable = t;
            }
          }
          if (txnErr != null) {
            try {
              this.hub.dataRun.rollback(builders);
            } catch (Throwable t) {
              if (firstThrowable == null) {
                firstThrowable = t;
                Fatal.addSuppressed(firstThrowable, txnErr);
              } else {
                Fatal.addSuppressed(firstThrowable, t);
              }
            }
          }
          if (firstThrowable == null) {
            try {
              this.hub.dataRun.end();
            } catch (Throwable t) {
              firstThrowable = t;
              if (txnErr != null) {
                Fatal.addSuppressed(firstThrowable, txnErr);
              }
            }
          }
          if (firstThrowable != null) {
            this.hub.dataRun.abend();
            throw Fatal.throwable(firstThrowable);
          }
          if (txnErr != null) {
            throw txnErr;
          }
          break;
        }
      default: // Block:
        {
          Err txnErr = new Err(new LogicError.FailToRunLogic(this.errors));
          var builders = this.hub.dataRun.newTxnFailureReportBuilders(txnErr);
          Throwable firstThrowable = null;
          try {
            this.hub.dataRun.rollback(builders);
          } catch (Throwable t) {
            firstThrowable = t;
            Fatal.addSuppressed(firstThrowable, txnErr);
          }
          if (firstThrowable == null) {
            try {
              this.hub.dataRun.end();
            } catch (Throwable t) {
              firstThrowable = t;
              Fatal.addSuppressed(firstThrowable, txnErr);
            }
          }
          if (firstThrowable != null) {
            this.hub.dataRun.abend();
            throw Fatal.throwable(firstThrowable);
          }
          throw txnErr;
        }
    }
  }

  private void rollbackAndAbendInFatal(Throwable prevThrowable) {
    var txnErr = new Err(new LogicError.FailToRunLogic(this.errors));
    var builders = this.hub.dataRun.newTxnFailureReportBuilders(txnErr);
    try {
      this.hub.dataRun.rollback(builders);
    } catch (Throwable t) {
      Fatal.addSuppressed(prevThrowable, t);
    } finally {
      this.hub.dataRun.abend();
    }
  }
}

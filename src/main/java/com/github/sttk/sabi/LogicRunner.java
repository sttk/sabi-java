/*
 * LogicRunner.java
 * Copyright (C) 2026-2027 Takayuki Sato. All Rights Reserved.
 */
package com.github.sttk.sabi;

import com.github.sttk.errs.Err;
import java.util.List;
import java.util.Objects;

/**
 * Manages local {@link DataSrc} registrations and executes {@link Logic} units against a {@link
 * DataHub} in either non-transactional or transactional scopes.
 */
public final class LogicRunner implements AutoCloseable {
  final DataHub hub;

  /**
   * Constructs a new {@code LogicRunner} that executes logic against the specified {@link DataHub}.
   *
   * <p>The runner takes over the {@code hub}: closing the runner also closes the {@code hub}.
   *
   * @param hub the {@link DataHub} passed to logic executions; must not be {@code null}
   * @throws NullPointerException if {@code hub} is {@code null}
   */
  public LogicRunner(DataHub hub) {
    this.hub = Objects.requireNonNull(hub, "hub");
  }

  /** Closes the underlying {@link DataHub} and releases all local data sources and connections. */
  @Override
  public void close() {
    this.hub.close();
  }

  /**
   * Registers a session-local {@link DataSrc} under the specified name if execution has not yet
   * begun.
   *
   * @param name the logical name of the data source
   * @param ds the {@link DataSrc} instance to register
   */
  public void uses(String name, DataSrc ds) {
    this.hub.dataRun.uses(name, ds);
  }

  /**
   * Unregisters the data source associated with the specified name if execution has not yet begun.
   *
   * @param name the logical name of the data source to remove
   */
  public void disuses(String name) {
    this.hub.dataRun.disuses(name);
  }

  /**
   * Executes the specified {@link Logic} in a single non-transactional scope.
   *
   * @param <D> the type of data access interface expected by the logic
   * @param logic the logic unit to execute
   * @throws Err if the runner is in an abnormal state, local data source setup fails, or {@code
   *     logic} throws an {@link Err}
   */
  @SuppressWarnings("unchecked")
  public <D> void run(Logic<D> logic) throws Err {
    if (this.hub.dataRun.isAbnormal()) {
      throw new Err(new DataHubError.AbnormalState());
    }

    try {
      this.hub.dataRun.begin();
    } catch (Err err) {
      throw err;
    } catch (Throwable t) {
      this.hub.dataRun.abend();
      throw Fatal.throwable(t);
    }

    Err logicErr = null;
    try {
      logic.run((D) this.hub);
    } catch (Err err) {
      var ee = new ErrEntry(0, "LogicRunner#run(logic)", err);
      logicErr = new Err(new LogicError.FailToRunLogic(List.of(ee)));
    } catch (Throwable t) {
      this.hub.dataRun.abend();
      throw Fatal.throwable(t);
    }

    try {
      this.hub.dataRun.end();
    } catch (Throwable t) {
      this.hub.dataRun.abend();
      if (logicErr != null) {
        Fatal.addSuppressed(t, logicErr);
      }
      throw Fatal.throwable(t);
    }

    if (logicErr != null) {
      throw logicErr;
    }
  }

  /**
   * Starts a sequential non-transactional {@link LogicRun} chain.
   *
   * @return a new {@link LogicRun} instance
   */
  public LogicRun start() {
    return new LogicRun(this.hub, false);
  }

  /**
   * Executes the specified {@link Logic} within a transaction, automatically handling pre-commit,
   * commit, post-commit, rollback, and failure reporting.
   *
   * @param <D> the type of data access interface expected by the logic
   * @param logic the logic unit to execute within the transaction
   * @throws Err if the runner is in an abnormal state, local data source setup fails, {@code logic}
   *     throws an {@link Err}, or committing the transaction fails
   */
  @SuppressWarnings("unchecked")
  public <D> void txn(Logic<D> logic) throws Err {
    if (this.hub.dataRun.isAbnormal()) {
      throw new Err(new DataHubError.AbnormalState());
    }

    try {
      this.hub.dataRun.begin();
    } catch (Err err) {
      throw err;
    } catch (Throwable t) {
      this.hub.dataRun.abend();
      throw Fatal.throwable(t);
    }

    Throwable firstThrowable = null;
    Err txnErr = null;
    try {
      logic.run((D) this.hub);
    } catch (Err err) {
      var ee = new ErrEntry(0, "LogicRunner#txn(logic)", err);
      txnErr = new Err(new LogicError.FailToRunLogic(List.of(ee)));
    } catch (Throwable t) {
      var err = new Err(new LogicError.ThrowableOccurred(), t);
      var ee = new ErrEntry(0, "LogicRunner#txn(logic)", err);
      txnErr = new Err(new LogicError.FailToRunLogic(List.of(ee)));
      firstThrowable = t;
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
  }

  /**
   * Begins a sequential transactional {@link LogicTxn} chain.
   *
   * @return a new {@link LogicTxn} instance
   */
  public LogicTxn beginTxn() {
    return new LogicTxn(this.hub);
  }
}

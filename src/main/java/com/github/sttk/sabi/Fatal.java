/*
 * Fatal.java
 * Copyright (C) 2026 Takayuki Sato. All Rights Reserved.
 */
package com.github.sttk.sabi;

import java.lang.reflect.UndeclaredThrowableException;

class Fatal {
  static RuntimeException throwable(Throwable t) {
    if (t instanceof RuntimeException e) {
      throw e;
    } else if (t instanceof Error e) {
      throw e;
    } else {
      throw new UndeclaredThrowableException(t);
    }
  }

  static void addSuppressed(Throwable t, Throwable suppressed) {
    if (t != suppressed) {
      t.addSuppressed(suppressed);
    }
  }
}
